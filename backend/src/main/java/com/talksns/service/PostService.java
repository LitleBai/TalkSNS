package com.talksns.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.common.PageResult;
import com.talksns.dto.CreatePostRequest;
import com.talksns.entity.Post;
import com.talksns.entity.User;
import com.talksns.mapper.PostMapper;
import com.talksns.mapper.UserMapper;
import com.talksns.vo.PostVO;
import com.talksns.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** 动态业务逻辑 — 读接口带 Redis 缓存，写操作主动失效 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {

    /** 热度分 ZSET key */
    public static final String HOT_SCORE_KEY = "hot:posts";

    private final PostMapper postMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final CacheService cacheService;
    private final StringRedisTemplate redisTemplate;

    @Transactional
    public PostVO createPost(Long userId, CreatePostRequest request) {
        Post post = new Post();
        post.setUserId(userId);
        post.setContent(request.getContent());
        post.setImages(serializeImages(request.getImages()));
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setRepostCount(0);
        post.setStatus(1);

        postMapper.insert(post);

        // 失效时间线和用户动态缓存
        evictTimelineAndUserCache(userId);
        // 新帖加入热度排行榜
        updateHotScore(post.getId());

        User author = userMapper.selectById(userId);
        return toPostVO(post, author);
    }

    @Transactional
    public void deletePost(Long postId, Long userId) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动态不存在");
        }
        if (!post.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能删除自己的动态");
        }
        postMapper.deleteById(postId);

        // 失效详情、时间线和该用户的动态列表缓存
        cacheService.delete(CacheService.KEY_POST_DETAIL + postId);
        evictTimelineAndUserCache(userId);
    }

    /** 编辑动态（仅作者可编辑文本和图片） */
    @Transactional
    public PostVO updatePost(Long postId, Long userId, String content, List<String> images) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动态不存在");
        }
        if (!post.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能编辑自己的动态");
        }
        post.setContent(content);
        post.setImages(serializeImages(images));
        postMapper.updateById(post);

        // 失效详情和列表缓存
        cacheService.delete(CacheService.KEY_POST_DETAIL + postId);
        evictTimelineAndUserCache(userId);

        User author = userMapper.selectById(userId);
        return toPostVO(post, author);
    }

    /** 查询单条动态（缓存 10 分钟） */
    public PostVO getPostById(Long postId) {
        String key = CacheService.KEY_POST_DETAIL + postId;
        Optional<PostVO> cached = cacheService.get(key, PostVO.class);
        if (cached.isPresent()) return cached.get();

        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动态不存在");
        }
        User author = userMapper.selectById(post.getUserId());
        PostVO vo = toPostVO(post, author);
        cacheService.set(key, vo, CacheService.TTL_POST_DETAIL);
        return vo;
    }

    /** 首页时间线（缓存 5 分钟） */
    public PageResult<PostVO> getTimeline(int page, int pageSize) {
        String key = CacheService.KEY_POST_TIMELINE + page + ":" + pageSize;
        JavaType javaType = objectMapper.getTypeFactory()
                .constructParametricType(PageResult.class, PostVO.class);
        Optional<PageResult<PostVO>> cached = cacheService.get(key, javaType);
        if (cached.isPresent()) return cached.get();

        IPage<Post> postPage = postMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<Post>()
                        .eq(Post::getStatus, 1)
                        .orderByDesc(Post::getCreatedAt));

        PageResult<PostVO> result = buildPostVOPage(postPage);
        cacheService.set(key, result, CacheService.TTL_POST_LIST);
        return result;
    }

    /** 用户动态列表（缓存 5 分钟） */
    public PageResult<PostVO> getUserPosts(Long userId, int page, int pageSize) {
        String key = CacheService.KEY_POST_USER + userId + ":" + page + ":" + pageSize;
        JavaType javaType = objectMapper.getTypeFactory()
                .constructParametricType(PageResult.class, PostVO.class);
        Optional<PageResult<PostVO>> cached = cacheService.get(key, javaType);
        if (cached.isPresent()) return cached.get();

        IPage<Post> postPage = postMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<Post>()
                        .eq(Post::getUserId, userId)
                        .eq(Post::getStatus, 1)
                        .orderByDesc(Post::getCreatedAt));

        PageResult<PostVO> result = buildPostVOPage(postPage);
        cacheService.set(key, result, CacheService.TTL_POST_LIST);
        return result;
    }

    /**
     * 热门动态（按热度分降序，Redis ZSET + MySQL 回查）
     * 热度公式：engagement / (ageHours + 2)^1.5
     *   engagement = likeCount×3 + commentCount×2 + repostCount×5
     */
    public PageResult<PostVO> getHotPosts(int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        int fetchSize = pageSize + 5; // 多取几条防止 ZSET 中有已删除/隐藏的帖子

        Set<String> idSet = redisTemplate.opsForZSet()
                .reverseRange(HOT_SCORE_KEY, offset, offset + fetchSize - 1);
        if (idSet == null || idSet.isEmpty()) {
            return PageResult.empty(page, pageSize);
        }

        List<Long> ids = idSet.stream().map(Long::valueOf).toList();
        List<Post> posts = postMapper.selectBatchIds(ids).stream()
                .filter(p -> p.getStatus() == 1)
                .limit(pageSize)
                .toList();

        if (posts.isEmpty()) {
            return PageResult.empty(page, pageSize);
        }

        // 批量查作者
        List<Long> userIds = posts.stream().map(Post::getUserId).distinct().toList();
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<PostVO> voList = posts.stream()
                .map(p -> toPostVO(p, userMap.get(p.getUserId())))
                .toList();

        Long total = redisTemplate.opsForZSet().zCard(HOT_SCORE_KEY);
        return new PageResult<>(voList, total != null ? total : 0, page, pageSize);
    }

    /** 计算并更新帖子的热度分到 ZSET，帖子被删除/隐藏时移除 */
    public void updateHotScore(Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            redisTemplate.opsForZSet().remove(HOT_SCORE_KEY, String.valueOf(postId));
            return;
        }
        double score = calculateHotScore(post);
        redisTemplate.opsForZSet().add(HOT_SCORE_KEY, String.valueOf(postId), score);
    }

    /** 热度分计算：互动加权 ÷ 时间衰减 */
    private double calculateHotScore(Post post) {
        long ageMillis = System.currentTimeMillis()
                - post.getCreatedAt().toInstant(ZoneOffset.UTC).toEpochMilli();
        double ageHours = Math.max(0, ageMillis) / (1000.0 * 3600.0);
        double engagement = post.getLikeCount() * 3.0
                + post.getCommentCount() * 2.0
                + post.getRepostCount() * 5.0;
        return engagement / Math.pow(ageHours + 2.0, 1.5);
    }

    /** 失效时间线全部页 + 该用户全部页 */
    private void evictTimelineAndUserCache(Long userId) {
        cacheService.deleteByPattern(CacheService.KEY_POST_TIMELINE + "*");
        cacheService.deleteByPattern(CacheService.KEY_POST_USER + userId + ":*");
    }

    private PageResult<PostVO> buildPostVOPage(IPage<Post> postPage) {
        if (postPage.getRecords().isEmpty()) {
            return PageResult.empty((int) postPage.getCurrent(), (int) postPage.getSize());
        }

        // 批量查询作者
        List<Long> userIds = postPage.getRecords().stream()
                .map(Post::getUserId)
                .distinct()
                .toList();

        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<PostVO> voList = postPage.getRecords().stream()
                .map(post -> toPostVO(post, userMap.get(post.getUserId())))
                .toList();

        return new PageResult<>(voList, postPage.getTotal(),
                (int) postPage.getCurrent(), (int) postPage.getSize());
    }

    private PostVO toPostVO(Post post, User author) {
        return PostVO.builder()
                .id(post.getId())
                .content(post.getContent())
                .images(parseImages(post.getImages()))
                .repostOfId(post.getRepostOfId())
                .likeCount(post.getLikeCount())
                .commentCount(post.getCommentCount())
                .repostCount(post.getRepostCount())
                .user(author != null ? toUserVO(author) : null)
                .createdAt(post.getCreatedAt())
                .build();
    }

    private UserVO toUserVO(User user) {
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .bio(user.getBio())
                .gender(user.getGender())
                .location(user.getLocation())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private String serializeImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(images);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "图片数据格式错误");
        }
    }

    private List<String> parseImages(String imagesJson) {
        if (imagesJson == null || imagesJson.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(imagesJson, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return Collections.emptyList();
        }
    }
}