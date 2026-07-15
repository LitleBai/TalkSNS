package com.talksns.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.common.PageResult;
import com.talksns.entity.Conversation;
import com.talksns.entity.Message;
import com.talksns.entity.User;
import com.talksns.mapper.ConversationMapper;
import com.talksns.mapper.MessageMapper;
import com.talksns.mapper.UserMapper;
import com.talksns.vo.ConversationVO;
import com.talksns.vo.MessageVO;
import com.talksns.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** 私信业务逻辑 */
@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final UserService userService;

    /** 发送私信 — 自动查找或创建会话，更新最后消息摘要 */
    @Transactional
    public MessageVO sendMessage(Long senderId, Long receiverId, String content) {
        if (senderId.equals(receiverId)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "不能给自己发私信");
        }
        // 接收者必须存在
        User receiver = userMapper.selectById(receiverId);
        if (receiver == null || receiver.getStatus() != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }

        Conversation conv = getOrCreateConversation(senderId, receiverId);

        Message msg = new Message();
        msg.setConversationId(conv.getId());
        msg.setSenderId(senderId);
        msg.setContent(content);
        messageMapper.insert(msg);

        // 更新会话摘要
        conv.setLastMessage(content.length() > 50 ? content.substring(0, 50) + "..." : content);
        conv.setLastMessageAt(msg.getCreatedAt());
        conversationMapper.updateById(conv);

        User sender = userMapper.selectById(senderId);
        return toMessageVO(msg, sender);
    }

    /** 获取当前用户的会话列表（按最后消息时间倒序） */
    public List<ConversationVO> getConversations(Long userId) {
        List<Conversation> list = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                        .and(w -> w.eq(Conversation::getUser1Id, userId)
                                .or().eq(Conversation::getUser2Id, userId))
                        .orderByDesc(Conversation::getLastMessageAt));

        if (list.isEmpty()) return Collections.emptyList();

        // 批量加载对方用户信息
        Set<Long> otherUserIds = new HashSet<>();
        for (Conversation c : list) {
            otherUserIds.add(c.getUser1Id().equals(userId) ? c.getUser2Id() : c.getUser1Id());
        }
        Map<Long, User> userMap = userMapper.selectBatchIds(otherUserIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return list.stream().map(c -> {
            Long otherId = c.getUser1Id().equals(userId) ? c.getUser2Id() : c.getUser1Id();
            return ConversationVO.builder()
                    .id(c.getId())
                    .otherUser(userService.toUserVO(userMap.get(otherId)))
                    .lastMessage(c.getLastMessage())
                    .lastMessageAt(c.getLastMessageAt())
                    .createdAt(c.getCreatedAt())
                    .build();
        }).toList();
    }

    /** 获取会话中的消息（分页，仅会话参与者可查看） */
    public PageResult<MessageVO> getMessages(Long conversationId, Long userId, int page, int pageSize) {
        Conversation conv = conversationMapper.selectById(conversationId);
        if (conv == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        if (!conv.getUser1Id().equals(userId) && !conv.getUser2Id().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看此会话");
        }

        IPage<Message> msgPage = messageMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversationId)
                        .orderByDesc(Message::getCreatedAt));

        if (msgPage.getRecords().isEmpty()) {
            return PageResult.empty((int) msgPage.getCurrent(), (int) msgPage.getSize());
        }

        // 批量加载发送者信息
        Set<Long> senderIds = msgPage.getRecords().stream()
                .map(Message::getSenderId).collect(Collectors.toSet());
        Map<Long, User> userMap = userMapper.selectBatchIds(senderIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        // 消息按时间正序返回（前端展示时从旧到新）
        List<MessageVO> voList = msgPage.getRecords().stream()
                .sorted(Comparator.comparing(Message::getCreatedAt))
                .map(m -> toMessageVO(m, userMap.get(m.getSenderId())))
                .toList();

        return new PageResult<>(voList, msgPage.getTotal(),
                (int) msgPage.getCurrent(), (int) msgPage.getSize());
    }

    /**
     * 查找或创建会话 — 保证 user1_id < user2_id
     */
    private Conversation getOrCreateConversation(Long userA, Long userB) {
        long smaller = Math.min(userA, userB);
        long larger = Math.max(userA, userB);

        Conversation conv = conversationMapper.selectOne(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getUser1Id, smaller)
                        .eq(Conversation::getUser2Id, larger));

        if (conv == null) {
            conv = new Conversation();
            conv.setUser1Id(smaller);
            conv.setUser2Id(larger);
            conv.setCreatedAt(LocalDateTime.now());
            conversationMapper.insert(conv);
        }
        return conv;
    }

    private MessageVO toMessageVO(Message msg, User sender) {
        return MessageVO.builder()
                .id(msg.getId())
                .conversationId(msg.getConversationId())
                .sender(sender != null ? userService.toUserVO(sender) : null)
                .content(msg.getContent())
                .createdAt(msg.getCreatedAt())
                .build();
    }
}