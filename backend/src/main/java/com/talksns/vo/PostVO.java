package com.talksns.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "动态视图")
public class PostVO {

    @Schema(description = "动态 ID")
    private Long id;

    @Schema(description = "文本内容")
    private String content;

    @Schema(description = "图片 URL 列表")
    private List<String> images;

    @Schema(description = "转发原动态 ID")
    private Long repostOfId;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "评论数")
    private Integer commentCount;

    @Schema(description = "转发数")
    private Integer repostCount;

    @Schema(description = "发布者")
    private UserVO user;

    @Schema(description = "发布时间")
    private LocalDateTime createdAt;

    @Schema(description = "当前用户是否已点赞")
    private Boolean isLiked;
}