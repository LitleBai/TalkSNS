package com.talksns.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户信息视图")
public class UserVO {

    @Schema(description = "用户 ID")
    private Long id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像 URL")
    private String avatar;

    @Schema(description = "简介")
    private String bio;

    @Schema(description = "性别：0 未知 1 男 2 女")
    private Integer gender;

    @Schema(description = "所在地")
    private String location;

    @Schema(description = "注册时间")
    private LocalDateTime createdAt;

    // --- 关注关系字段（仅在需要时注入） ---

    @Schema(description = "当前用户是否关注了该用户")
    private Boolean isFollowing;

    @Schema(description = "关注数")
    private Long followingCount;

    @Schema(description = "粉丝数")
    private Long followerCount;
}