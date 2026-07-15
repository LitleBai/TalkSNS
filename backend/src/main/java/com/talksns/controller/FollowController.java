package com.talksns.controller;

import com.talksns.common.PageResult;
import com.talksns.common.Result;
import com.talksns.security.JwtAuthFilter;
import com.talksns.service.FollowService;
import com.talksns.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 关注关系接口 */
@RestController
@RequiredArgsConstructor
@Tag(name = "关注", description = "关注/取消关注、粉丝/关注列表")
public class FollowController {

    private final FollowService followService;

    /** 关注用户 */
    @PostMapping("/api/v1/follows/{userId}")
    @Operation(summary = "关注用户")
    public Result<Void> follow(@PathVariable Long userId, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        followService.follow(currentUserId, userId);
        return Result.success();
    }

    /** 取消关注 */
    @DeleteMapping("/api/v1/follows/{userId}")
    @Operation(summary = "取消关注")
    public Result<Void> unfollow(@PathVariable Long userId, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        followService.unfollow(currentUserId, userId);
        return Result.success();
    }

    /** 粉丝列表 */
    @GetMapping("/api/v1/users/{userId}/followers")
    @Operation(summary = "粉丝列表")
    public Result<PageResult<UserVO>> getFollowers(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        return Result.success(followService.getFollowers(userId, page, pageSize, currentUserId));
    }

    /** 关注列表 */
    @GetMapping("/api/v1/users/{userId}/following")
    @Operation(summary = "关注列表")
    public Result<PageResult<UserVO>> getFollowing(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        return Result.success(followService.getFollowing(userId, page, pageSize, currentUserId));
    }
}