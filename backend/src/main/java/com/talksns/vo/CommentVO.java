package com.talksns.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 评论视图对象 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "评论视图")
public class CommentVO {

    @Schema(description = "评论 ID")
    private Long id;

    @Schema(description = "所属动态 ID")
    private Long postId;

    @Schema(description = "父评论 ID")
    private Long parentId;

    @Schema(description = "评论内容")
    private String content;

    @Schema(description = "评论者")
    private UserVO user;

    @Schema(description = "子回复数量")
    private Long replyCount;

    @Schema(description = "评论时间")
    private LocalDateTime createdAt;
}