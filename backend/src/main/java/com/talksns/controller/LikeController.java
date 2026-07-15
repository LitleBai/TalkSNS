package com.talksns.controller;

import com.talksns.common.Result;
import com.talksns.security.JwtAuthFilter;
import com.talksns.service.LikeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 点赞接口 */
@RestController
@RequiredArgsConstructor
@Tag(name = "点赞", description = "点赞/取消点赞")
public class LikeController {

    private final LikeService likeService;

    @PostMapping("/api/v1/posts/{id}/like")
    @Operation(summary = "点赞动态")
    public Result<Void> like(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        likeService.like(userId, id);
        return Result.success();
    }

    @DeleteMapping("/api/v1/posts/{id}/like")
    @Operation(summary = "取消点赞")
    public Result<Void> unlike(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        likeService.unlike(userId, id);
        return Result.success();
    }
}