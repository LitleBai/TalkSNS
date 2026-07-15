package com.talksns.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 消息视图 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "消息视图")
public class MessageVO {

    @Schema(description = "消息 ID")
    private Long id;

    @Schema(description = "所属会话 ID")
    private Long conversationId;

    @Schema(description = "发送者信息")
    private UserVO sender;

    @Schema(description = "消息内容")
    private String content;

    @Schema(description = "发送时间")
    private LocalDateTime createdAt;
}