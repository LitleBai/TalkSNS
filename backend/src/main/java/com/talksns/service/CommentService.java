package com.talksns.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.common.PageResult;
import com.talksns.dto.CreateCommentRequest;
import com.talksns.entity.Comment;
import com.talksns.entity.Post;
import com.talksns.entity.User;
import com.talksns.mapper.CommentMapper;
import com.talksns.mapper.PostMapper;
import com.talksns.mapper.UserMapper;
import com.talksns.vo.CommentVO;
import com.talksns.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** 评论业务逻辑 — 读接口带 Redis 缓存，写操作主动失效 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentMapper commentMapper;
    private final PostMapper postMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final CacheService cacheService;
    private final PostService postService;

    /** 发表评论（支持楼中楼） */
    @Transactional
    public CommentVO create(Long userId, Long postId, CreateCommentRequest request) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动态不存在");
        }
        // 楼中楼：校验父评论存在
        if (request.getParentId() != null) {
            Comment parent = commentMapper.selectById(request.getParentId());
            if (parent == null || !parent.getPostId().equals(postId)) {
                throw new BusinessException(ErrorCode.PARAM_INVALID, "父评论不存在");
            }
        }

        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setParentId(request.getParentId());
        comment.setContent(request.getContent());
        commentMapper.insert(comment);

        // 更新动态评论计数
        post.setCommentCount(post.getCommentCount() + 1);
        postMapper.updateById(post);

        // 失效相关缓存：帖子详情 + 该帖评论列表
        evictCommentAndPostCache(postId);
        // 更新热度分
        postService.updateHotScore(postId);

        User author = userMapper.selectById(userId);
        return toCommentVO(comment, author);
    }

    /** 删除评论 — 仅作者或动态作者可删 */
    @Transactional
    public void delete(Long commentId, Long userId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        // 权限校验：评论作者或动态作者可删
        Post post = postMapper.selectById(comment.getPostId());
        boolean isCommentAuthor = comment.getUserId().equals(userId);
        boolean isPostAuthor = post != null && post.getUserId().equals(userId);
        if (!isCommentAuthor && !isPostAuthor) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权删除此评论");
        }
        commentMapper.deleteById(commentId);
        // 更新计数
        if (post != null) {
            post.setCommentCount(Math.max(0, post.getCommentCount() - 1));
            postMapper.updateById(post);
        }

        // 失效相关缓存
        evictCommentAndPostCache(comment.getPostId());
        // 更新热度分
        postService.updateHotScore(comment.getPostId());
    }

    /** 获取动态的顶级评论列表（缓存 3 分钟） */
    public PageResult<CommentVO> getComments(Long postId, int page, int pageSize) {
        String key = CacheService.KEY_COMMENT_POST + postId + ":" + page + ":" + pageSize;
        JavaType javaType = objectMapper.getTypeFactory()
                .constructParametricType(PageResult.class, CommentVO.class);
        Optional<PageResult<CommentVO>> cached = cacheService.get(key, javaType);
        if (cached.isPresent()) return cached.get();

        IPage<Comment> commentPage = commentMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getPostId, postId)
                        .isNull(Comment::getParentId)
                        .orderByAsc(Comment::getCreatedAt));

        PageResult<CommentVO> result;
        if (commentPage.getRecords().isEmpty()) {
            result = PageResult.empty(page, pageSize);
        } else {
            result = buildCommentVOPage(commentPage);
        }
        cacheService.set(key, result, CacheService.TTL_COMMENT);
        return result;
    }

    /** 获取某条评论的子回复（缓存 3 分钟） */
    public PageResult<CommentVO> getReplies(Long commentId, int page, int pageSize) {
        String key = CacheService.KEY_COMMENT_REPLY + commentId + ":" + page + ":" + pageSize;
        JavaType javaType = objectMapper.getTypeFactory()
                .constructParametricType(PageResult.class, CommentVO.class);
        Optional<PageResult<CommentVO>> cached = cacheService.get(key, javaType);
        if (cached.isPresent()) return cached.get();

        IPage<Comment> replyPage = commentMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getParentId, commentId)
                        .orderByAsc(Comment::getCreatedAt));

        PageResult<CommentVO> result;
        if (replyPage.getRecords().isEmpty()) {
            result = PageResult.empty(page, pageSize);
        } else {
            result = buildCommentVOPage(replyPage);
        }
        cacheService.set(key, result, CacheService.TTL_COMMENT);
        return result;
    }

    /** 失效帖子详情缓存 + 该帖全部评论缓存 */
    private void evictCommentAndPostCache(Long postId) {
        cacheService.delete(CacheService.KEY_POST_DETAIL + postId);
        cacheService.deleteByPattern(CacheService.KEY_COMMENT_POST + postId + ":*");
    }

    private PageResult<CommentVO> buildCommentVOPage(IPage<Comment> commentPage) {
        // 批量加载评论者信息
        var userIds = commentPage.getRecords().stream().map(Comment::getUserId).distinct().toList();
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        var list = commentPage.getRecords().stream()
                .map(c -> toCommentVO(c, userMap.get(c.getUserId())))
                .toList();

        return new PageResult<>(list, commentPage.getTotal(),
                (int) commentPage.getCurrent(), (int) commentPage.getSize());
    }

    private CommentVO toCommentVO(Comment comment, User author) {
        // 统计子回复数量
        long replyCount = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getParentId, comment.getId()));

        return CommentVO.builder()
                .id(comment.getId())
                .postId(comment.getPostId())
                .parentId(comment.getParentId())
                .content(comment.getContent())
                .user(toSimpleUserVO(author))
                .replyCount(replyCount)
                .createdAt(comment.getCreatedAt())
                .build();
    }

    private UserVO toSimpleUserVO(User user) {
        if (user == null) return null;
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .build();
    }
}