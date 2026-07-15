package com.talksns.controller;

import com.talksns.common.PageResult;
import com.talksns.common.Result;
import com.talksns.dto.CreateCommentRequest;
import com.talksns.security.JwtAuthFilter;
import com.talksns.service.CommentService;
import com.talksns.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 评论接口 */
@RestController
@RequiredArgsConstructor
@Tag(name = "评论", description = "发表/查看/删除评论")
public class CommentController {

    private final CommentService commentService;

    @PostMapping("/api/v1/posts/{id}/comments")
    @Operation(summary = "发表评论（支持楼中楼回复）")
    public Result<CommentVO> create(
            @PathVariable Long id,
            @Valid @RequestBody CreateCommentRequest request,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        CommentVO vo = commentService.create(userId, id, request);
        return Result.success(vo);
    }

    @GetMapping("/api/v1/posts/{id}/comments")
    @Operation(summary = "获取动态评论列表（缓存 3 分钟，新评论后立即刷新）")
    public Result<PageResult<CommentVO>> list(
            @PathVariable Long id,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(commentService.getComments(id, page, pageSize));
    }

    @GetMapping("/api/v1/comments/{id}/replies")
    @Operation(summary = "获取某条评论的子回复（缓存 3 分钟）")
    public Result<PageResult<CommentVO>> replies(
            @PathVariable Long id,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(commentService.getReplies(id, page, pageSize));
    }

    @DeleteMapping("/api/v1/comments/{id}")
    @Operation(summary = "删除评论（仅作者或动态作者可删）")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        commentService.delete(id, userId);
        return Result.success();
    }
}