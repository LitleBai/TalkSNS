package com.talksns.controller;

import com.talksns.common.Result;
import com.talksns.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/** 文件上传接口 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "文件", description = "图片上传 / 删除")
public class FileController {

    private final FileService fileService;

    @PostMapping("/files/upload")
    @Operation(summary = "上传图片至对象存储，返回 CDN 加速 URL")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        String url = fileService.upload(file);
        return Result.success(Map.of("url", url));
    }

    @DeleteMapping("/files/{objectKey}")
    @Operation(summary = "删除已上传的文件")
    public Result<Void> delete(@PathVariable String objectKey) {
        fileService.delete(objectKey);
        return Result.success();
    }
}