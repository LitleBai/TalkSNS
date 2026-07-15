package com.talksns.service.storage;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.region.Region;
import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.config.TalkSnsProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.InputStream;

/** 腾讯云 COS 文件存储实现 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "talksns.storage.provider", havingValue = "cos")
public class CosFileStorageService implements FileStorageService {

    private final TalkSnsProperties properties;
    private COSClient client;

    @PostConstruct
    void init() {
        TalkSnsProperties.Cos cfg = properties.getCos();
        COSCredentials cred = new BasicCOSCredentials(cfg.getSecretId(), cfg.getSecretKey());
        ClientConfig config = new ClientConfig(new Region(cfg.getRegion()));
        this.client = new COSClient(cred, config);
        log.info("COS 客户端已初始化: region={}, bucket={}", cfg.getRegion(), cfg.getBucket());
    }

    @Override
    public String upload(String objectKey, InputStream inputStream, String contentType, long size) {
        TalkSnsProperties.Cos cfg = properties.getCos();
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(contentType);
        metadata.setContentLength(size);

        PutObjectRequest request = new PutObjectRequest(cfg.getBucket(), objectKey, inputStream, metadata);
        try {
            client.putObject(request);
        } catch (CosClientException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件上传到 COS 失败");
        }
        return buildUrl(objectKey, cfg);
    }

    @Override
    public void delete(String objectKey) {
        TalkSnsProperties.Cos cfg = properties.getCos();
        try {
            client.deleteObject(cfg.getBucket(), objectKey);
        } catch (CosClientException e) {
            log.warn("COS 删除文件失败: {}", objectKey, e);
        }
    }

    /** 构造公开访问 URL：优先 CDN 域名，否则使用 COS 默认域名 */
    private String buildUrl(String objectKey, TalkSnsProperties.Cos cfg) {
        String cdnDomain = properties.getCdn().getDomain();
        if (cdnDomain != null && !cdnDomain.isBlank()) {
            return cdnDomain + "/" + objectKey;
        }
        return "https://" + cfg.getBucket() + ".cos." + cfg.getRegion() + ".myqcloud.com/" + objectKey;
    }
}