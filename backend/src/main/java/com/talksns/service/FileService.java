package com.talksns.service;

import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.service.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

/** 文件上传服务：负责校验与对象命名，委托 FileStorageService 完成存储 */
@Service
@RequiredArgsConstructor
public class FileService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp"
    );
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final FileStorageService fileStorageService;

    /** 上传文件并返回公开访问 URL */
    public String upload(MultipartFile file) {
        validate(file);

        String ext = getExtension(file.getOriginalFilename());
        String objectKey = LocalDate.now().format(DATE_FMT)
                + "/" + UUID.randomUUID().toString().replace("-", "")
                + "." + ext.toLowerCase();

        try {
            return fileStorageService.upload(
                    objectKey,
                    file.getInputStream(),
                    file.getContentType(),
                    file.getSize()
            );
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "读取文件流失败");
        }
    }

    /** 删除文件 */
    public void delete(String objectKey) {
        fileStorageService.delete(objectKey);
    }

    private void validate(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件大小不能超过 10MB");
        }
        String ext = getExtension(file.getOriginalFilename());
        if (ext == null || !ALLOWED_EXTENSIONS.contains(ext.toLowerCase())) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "仅支持 jpg、png、gif、webp 格式");
        }
    }

    private String getExtension(String filename) {
        if (filename == null) return null;
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) return null;
        return filename.substring(dot + 1);
    }
}