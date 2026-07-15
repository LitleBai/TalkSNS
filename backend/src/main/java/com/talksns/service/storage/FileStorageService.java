package com.talksns.service.storage;

import java.io.InputStream;

/** 文件存储服务抽象接口 */
public interface FileStorageService {

    /**
     * 上传文件到对象存储
     * @param objectKey  对象键（如 2026/03/14/abc.jpg）
     * @param inputStream 文件流
     * @param contentType MIME 类型
     * @param size        文件大小（字节）
     * @return 公开访问 URL（CDN 域名或对象存储直连地址）
     */
    String upload(String objectKey, InputStream inputStream, String contentType, long size);

    /**
     * 从对象存储删除文件
     * @param objectKey 对象键
     */
    void delete(String objectKey);
}