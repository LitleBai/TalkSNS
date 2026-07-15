package com.talksns.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "发送私信请求")
public class SendMessageRequest {

    @NotBlank
    @Size(max = 500)
    @Schema(description = "消息内容", example = "你好！")
    private String content;
}