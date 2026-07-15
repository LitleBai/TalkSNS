package com.talksns.service.storage;

import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.config.TalkSnsProperties;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.InputStream;

/** MinIO 文件存储实现 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "talksns.storage.provider", havingValue = "minio", matchIfMissing = true)
public class MinioFileStorageService implements FileStorageService {

    private static final String PUBLIC_READ_POLICY = """
            {
              "Version": "2012-10-17",
              "Statement": [
                {
                  "Effect": "Allow",
                  "Principal": {"AWS": ["*"]},
                  "Action": ["s3:GetObject"],
                  "Resource": ["arn:aws:s3:::%s/*"]
                }
              ]
            }""";

    private final TalkSnsProperties properties;
    private MinioClient client;

    @PostConstruct
    void init() {
        TalkSnsProperties.Minio cfg = properties.getMinio();
        this.client = MinioClient.builder()
                .endpoint(cfg.getEndpoint())
                .credentials(cfg.getAccessKey(), cfg.getSecretKey())
                .build();
        ensureBucket(cfg.getBucket());
    }

    /** 确保桶存在且可公开读取 */
    private void ensureBucket(String bucket) {
        try {
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("MinIO 桶 {} 已创建", bucket);
            }
            // 始终设置公开读策略（桶已存在时可能被覆盖）
            String policy = PUBLIC_READ_POLICY.formatted(bucket);
            client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
            log.info("MinIO 桶 {} 公开读取策略已生效", bucket);
        } catch (Exception e) {
            throw new RuntimeException("MinIO 桶初始化失败: " + bucket, e);
        }
    }

    @Override
    public String upload(String objectKey, InputStream inputStream, String contentType, long size) {
        TalkSnsProperties.Minio cfg = properties.getMinio();
        try {
            client.putObject(PutObjectArgs.builder()
                    .bucket(cfg.getBucket())
                    .object(objectKey)
                    .stream(inputStream, size, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件上传到 MinIO 失败");
        }
        return buildUrl(objectKey);
    }

    @Override
    public void delete(String objectKey) {
        TalkSnsProperties.Minio cfg = properties.getMinio();
        try {
            client.removeObject(RemoveObjectArgs.builder()
                    .bucket(cfg.getBucket())
                    .object(objectKey)
                    .build());
        } catch (Exception e) {
            log.warn("MinIO 删除文件失败: {}", objectKey, e);
        }
    }

    /** 构造公开访问 URL：优先 CDN 域名，否则使用 MinIO 直连 */
    private String buildUrl(String objectKey) {
        String cdnDomain = properties.getCdn().getDomain();
        if (cdnDomain != null && !cdnDomain.isBlank()) {
            return cdnDomain + "/" + objectKey;
        }
        TalkSnsProperties.Minio cfg = properties.getMinio();
        return cfg.getEndpoint() + "/" + cfg.getBucket() + "/" + objectKey;
    }
}