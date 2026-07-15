package com.talksns.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "发布动态请求")
public class CreatePostRequest {

    @NotBlank(message = "内容不能为空")
    @Size(max = 5000, message = "内容不能超过 5000 字")
    @Schema(description = "文本内容", example = "今天天气真好！")
    private String content;

    @Size(max = 9, message = "最多上传 9 张图片")
    @Schema(description = "图片 URL 列表", example = "[\"https://example.com/a.jpg\"]")
    private List<String> images;
}