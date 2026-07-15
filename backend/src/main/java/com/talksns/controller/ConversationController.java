package com.talksns.controller;

import com.talksns.common.PageResult;
import com.talksns.common.Result;
import com.talksns.dto.SendMessageRequest;
import com.talksns.security.JwtAuthFilter;
import com.talksns.service.ConversationService;
import com.talksns.vo.ConversationVO;
import com.talksns.vo.MessageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 私信接口 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "私信", description = "会话列表与消息收发")
public class ConversationController {

    private final ConversationService conversationService;

    /** 获取当前用户的会话列表 */
    @GetMapping("/conversations")
    @Operation(summary = "会话列表（按最后消息时间倒序）")
    public Result<List<ConversationVO>> listConversations(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        return Result.success(conversationService.getConversations(userId));
    }

    /** 获取某会话的消息（分页） */
    @GetMapping("/conversations/{id}/messages")
    @Operation(summary = "获取会话消息（分页，仅参与者可查看）")
    public Result<PageResult<MessageVO>> getMessages(
            @PathVariable Long id,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "20") int pageSize,
            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        return Result.success(conversationService.getMessages(id, userId, page, pageSize));
    }

    /** 给指定用户发私信（自动创建或查找会话） */
    @PostMapping("/conversations/{userId}/messages")
    @Operation(summary = "发送私信（自动创建或复用会话）")
    public Result<MessageVO> sendMessage(
            @PathVariable Long userId,
            @Valid @RequestBody SendMessageRequest body,
            HttpServletRequest request) {
        Long senderId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        MessageVO vo = conversationService.sendMessage(senderId, userId, body.getContent());
        return Result.success(vo);
    }
}