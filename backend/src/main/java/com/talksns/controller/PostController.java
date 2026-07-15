package com.talksns.controller;

import com.talksns.common.PageResult;
import com.talksns.common.Result;
import com.talksns.dto.CreatePostRequest;
import com.talksns.dto.UpdatePostRequest;
import com.talksns.security.JwtAuthFilter;
import com.talksns.service.LikeService;
import com.talksns.service.PostService;
import com.talksns.vo.PostVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "动态", description = "发布、删除、编辑、查看动态")
public class PostController {

    private final PostService postService;
    private final LikeService likeService;

    @PostMapping("/posts")
    @Operation(summary = "发布动态")
    public Result<PostVO> createPost(@Valid @RequestBody CreatePostRequest request,
                                     HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        PostVO vo = postService.createPost(userId, request);
        return Result.success(vo);
    }

    @DeleteMapping("/posts/{id}")
    @Operation(summary = "删除动态")
    public Result<Void> deletePost(@PathVariable Long id,
                                   HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        postService.deletePost(id, userId);
        return Result.success();
    }

    @PutMapping("/posts/{id}")
    @Operation(summary = "编辑动态（仅作者可编辑）")
    public Result<PostVO> updatePost(@PathVariable Long id,
                                     @Valid @RequestBody UpdatePostRequest request,
                                     HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        PostVO vo = postService.updatePost(id, userId, request.getContent(), request.getImages());
        return Result.success(vo);
    }

    @GetMapping("/posts/{id}")
    @Operation(summary = "动态详情（缓存 10 分钟，点赞/评论后立即刷新）")
    public Result<PostVO> getPost(@PathVariable Long id, HttpServletRequest request) {
        PostVO vo = postService.getPostById(id);
        Long currentUserId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        vo.setIsLiked(likeService.isLiked(currentUserId, id));
        return Result.success(vo);
    }

    @GetMapping("/posts/timeline")
    @Operation(summary = "首页时间线（缓存 5 分钟，发帖后立即刷新）")
    public Result<PageResult<PostVO>> getTimeline(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "20") int pageSize) {
        PageResult<PostVO> result = postService.getTimeline(page, pageSize);
        return Result.success(result);
    }

    @GetMapping("/users/{id}/posts")
    @Operation(summary = "用户动态列表（缓存 5 分钟，发帖后立即刷新）")
    public Result<PageResult<PostVO>> getUserPosts(
            @PathVariable Long id,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "20") int pageSize) {
        PageResult<PostVO> result = postService.getUserPosts(id, page, pageSize);
        return Result.success(result);
    }

    @GetMapping("/posts/hot")
    @Operation(summary = "热门动态（按互动数+时间衰减排序，Redis ZSET）")
    public Result<PageResult<PostVO>> getHotPosts(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "20") int pageSize) {
        PageResult<PostVO> result = postService.getHotPosts(page, pageSize);
        return Result.success(result);
    }
}