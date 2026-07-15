package com.talksns.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 会话视图 — 包含对方用户信息和最后消息摘要 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "会话视图")
public class ConversationVO {

    @Schema(description = "会话 ID")
    private Long id;

    @Schema(description = "对方用户信息")
    private UserVO otherUser;

    @Schema(description = "最后一条消息摘要")
    private String lastMessage;

    @Schema(description = "最后消息时间")
    private LocalDateTime lastMessageAt;

    @Schema(description = "会话创建时间")
    private LocalDateTime createdAt;
}