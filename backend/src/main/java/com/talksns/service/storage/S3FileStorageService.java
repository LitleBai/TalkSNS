package com.talksns.service.storage;

import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.InputStream;

/** S3 文件存储占位实现，生产环境配置后启用 */
@Service
@ConditionalOnProperty(name = "talksns.storage.provider", havingValue = "s3")
public class S3FileStorageService implements FileStorageService {

    @Override
    public String upload(String objectKey, InputStream inputStream, String contentType, long size) {
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "S3 存储实现待配置");
    }

    @Override
    public void delete(String objectKey) {
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "S3 存储实现待配置");
    }
}