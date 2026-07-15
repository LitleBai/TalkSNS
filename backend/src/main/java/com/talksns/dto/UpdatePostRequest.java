package com.talksns.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/** 编辑动态请求 */
@Data
public class UpdatePostRequest {

    @NotBlank(message = "动态内容不能为空")
    private String content;

    /** 图片 URL 列表（覆盖原有图片） */
    private List<String> images;
}