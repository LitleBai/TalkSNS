<img width="2499" height="1130" alt="image" src="https://github.com/user-attachments/assets/4de56ba9-ffd2-4978-bda4-4999f99e70c5" />
<img width="2499" height="1118" alt="image" src="https://github.com/user-attachments/assets/6fb8d384-004b-4b87-be8c-70d0e7b979e5" />
<img width="2497" height="1121" alt="image" src="https://github.com/user-attachments/assets/b2c5b5c4-e889-4d69-bc32-845b2804395b" />
<img width="2511" height="1102" alt="image" src="https://github.com/user-attachments/assets/90eee6c5-ff1b-4991-b1e3-33adb4e09b9e" />

### 用户与认证

**后端**
| 文件 | 说明 |
|------|------|
| `entity/User.java` | 用户实体 |
| `mapper/UserMapper.java` | MyBatis-Plus Mapper |
| `service/UserService.java` | 注册/登录/登出/刷新 Token（Refresh Token 轮换） |
| `service/UserService.java` | `getCurrentUser` / `updateProfile` |
| `controller/AuthController.java` | POST register/login/logout/refresh |
| `controller/UserController.java` | GET/PUT `/users/me`, GET `/users/{id}` |
| `security/JwtUtil.java` | JWT Access Token + Refresh Token 生成/解析 |
| `security/JwtAuthFilter.java` | 拦截器，Bearer Token 校验 + 黑名单检查，`/auth/refresh` 白名单放行 |
| `dto/RegisterRequest.java` / `LoginRequest.java` / `RefreshRequest.java` / `UpdateUserRequest.java` | 请求 DTO |
| `vo/AuthResponse.java` / `UserVO.java` | 响应 VO |

**前端**
| 文件 | 说明 |
|------|------|
| `stores/auth.ts` | Pinia 认证状态（token/user 持久化 + refresh 方法） |
| `api/auth.ts` | 注册/登录/登出/刷新 API |
| `api/request.ts` | Axios 401 拦截器自动刷新 Token（刷新锁防并发） |
| `types/auth.ts` | LoginRequest / RegisterRequest / RefreshRequest / AuthTokenResponse 类型 |
| `api/user.ts` | 用户资料 API |
| `views/auth/LoginView.vue` / `RegisterView.vue` | 登录/注册页 |
| `views/profile/ProfileView.vue` | 个人设置（昵称/头像/简介/性别/所在地） |
| `router/index.ts` | 路由守卫 |
| `utils/storage.ts` | localStorage 封装 |

### 关注关系

**后端**
| 文件 | 说明 |
|------|------|
| `entity/Follow.java` | 关注实体 |
| `mapper/FollowMapper.java` | MyBatis-Plus Mapper |
| `service/FollowService.java` | follow/unfollow/isFollowing/count/followers/following 列表 |
| `controller/FollowController.java` | POST/DELETE follows, GET followers/following（分页） |

**前端**
| 文件 | 说明 |
|------|------|
| `api/follow.ts` | 关注/取消关注/粉丝列表/关注列表 API |
| `views/user/UserProfileView.vue` | 用户主页 + 关注按钮 + 统计 + 动态列表 |

### 动态模块

**后端**
| 文件 | 说明 |
|------|------|
| `entity/Post.java` | 动态实体（images 存 JSON） |
| `mapper/PostMapper.java` | MyBatis-Plus Mapper |
| `service/PostService.java` | createPost / deletePost / getPostById / getTimeline / getUserPosts / getHotPosts / updateHotScore |
| `controller/PostController.java` | POST/DELETE/GET posts, GET timeline, GET user posts |
| `dto/CreatePostRequest.java` | 发布动态请求 DTO |
| `vo/PostVO.java` | 含 isLiked 字段 |

**前端**
| 文件 | 说明 |
|------|------|
| `api/post.ts` | 发布/删除/查看/时间线 API |
| `types/post.ts` | Post / CreatePostRequest 类型 |
| `components/post/PostCard.vue` | 动态卡片（头像/昵称/时间/内容/图片/互动） |
| `components/post/PostPublisher.vue` | 发布组件（文本+图片选择+预览） |
| `views/HomeView.vue` | 首页时间线 |
| `views/PostDetailView.vue` | 动态详情 |

### 互动模块

**后端**
| 文件 | 说明 |
|------|------|
| `entity/Comment.java` / `entity/Like.java` | 评论/点赞实体 |
| `mapper/CommentMapper.java` / `mapper/LikeMapper.java` | MyBatis-Plus Mapper |
| `service/CommentService.java` | 创建评论/获取列表/删除/同步帖子评论数 |
| `service/LikeService.java` | 切换点赞/检查状态/同步帖子点赞数 |
| `controller/CommentController.java` | POST/GET/DELETE comments |
| `controller/LikeController.java` | POST/DELETE like |
| `dto/CreateCommentRequest.java` | 发表评论请求 DTO |
| `vo/CommentVO.java` | 评论视图（含评论者 UserVO） |

**前端**
| 文件 | 说明 |
|------|------|
| `api/comment.ts` | 评论 CRUD API |
| `api/like.ts` | 点赞/取消点赞 API |
| `types/comment.ts` | Comment / CreateCommentRequest 类型 |
| `PostCard.vue` | 点赞按钮（乐观更新+回滚），评论入口可跳转详情 |
| `PostDetailView.vue` | 评论列表 + 发送评论 + 删除评论 |

### 文件上传（CDN + 对象存储）

**后端**
| 文件 | 说明 |
|------|------|
| `service/storage/FileStorageService.java` | 接口：upload / delete |
| `service/storage/MinioFileStorageService.java` | MinIO 实现（开发环境，启动时自动建桶+公开读策略） |
| `service/storage/CosFileStorageService.java` | 腾讯云 COS 实现（生产环境） |
| `service/storage/S3FileStorageService.java` | AWS S3 占位实现 |
| `service/FileService.java` | 委托 FileStorageService，负责校验+对象命名 |
| `controller/FileController.java` | POST `/files/upload` + DELETE `/files/{objectKey}` |
| `config/TalkSnsProperties.java` | 新增 Storage / Cdn / Minio / Cos 配置类 |
| `config/WebConfig.java` | 移除本地文件映射（对象存储直连） |
| `pom.xml` | 新增 minio + cos_api SDK |

**前端**
| 文件 | 说明 |
|------|------|
| `api/file.ts` | uploadImageApi |

---


### 用户搜索与发现

| 文件 | 说明 |
|------|------|
| `UserService.java` | `searchUsers(keyword)` — username/nickname LIKE 分页查询 |
| `UserController.java` | `GET /users/search` |
| `api/user.ts` | `searchUsersApi()` |
| `views/ExploreView.vue` | 搜索页：输入框→用户卡片列表→分页 |
| `router/index.ts` | `/explore` 路由 |
| `AppSidebar.vue` | "发现用户"菜单项 |

### 账户与内容管理

| 文件 | 说明 |
|------|------|
| `dto/ChangePasswordRequest.java` | 修改密码请求 DTO |
| `dto/UpdatePostRequest.java` | 编辑动态请求 DTO |
| `UserService.java` | `changePassword()` — 验证原密码→BCrypt 新密码 |
| `UserController.java` | `PUT /users/me/password` |
| `PostService.java` | `updatePost()` — 验证作者→更新 content/images |
| `PostController.java` | `PUT /posts/{id}` |
| `api/user.ts` | `changePasswordApi()` |
| `api/post.ts` | `updatePostApi()` |
| `ProfileView.vue` | 新增"修改密码"表单卡片 |
| `PostCard.vue` | 编辑按钮→textarea 内联编辑→保存/取消 |
| `UserProfileView.vue` | 关注/粉丝数点击→Dialog 分页列表 |

### 缓存与性能

| 文件 | 说明 |
|------|------|
| `service/CacheService.java` | Redis 缓存服务 — 帖子/评论/用户信息缓存，TTL 策略 |
| `service/RateLimiterService.java` | 登录/注册限流 — Redis ZSET 滑动窗口，每 IP 每分钟最多 10 次 |
| `UserService.java` | `getCurrentUser()` 缓存 30 分钟，`updateProfile()`/`changePassword()` 失效 |
| `AuthController.java` | login/register 接口接入限流检查 |
| `utils/cache.ts` | 前端内存缓存（帖子/评论），TTL 与后端对齐 |

---



### 私信

**数据库**
| 表 | 说明 |
|------|------|
| `conversation` | 会话表（user1_id < user2_id 保证唯一） |
| `message` | 消息表（不可变记录） |

**后端**
| 文件 | 说明 |
|------|------|
| `entity/Conversation.java` | 会话实体 |
| `entity/Message.java` | 消息实体 |
| `mapper/ConversationMapper.java` | MyBatis-Plus Mapper |
| `mapper/MessageMapper.java` | MyBatis-Plus Mapper |
| `service/ConversationService.java` | sendMessage/getConversations/getMessages — 自动创建会话/权限校验/分页 |
| `controller/ConversationController.java` | GET `/conversations`, GET `/conversations/{id}/messages`, POST `/conversations/{userId}/messages` |
| `dto/SendMessageRequest.java` | 发送私信请求 DTO |
| `vo/ConversationVO.java` / `vo/MessageVO.java` | 会话/消息视图 |

**前端**
| 文件 | 说明 |
|------|------|
| `api/message.ts` | getConversationsApi / getMessagesApi / sendMessageApi |
| `types/message.ts` | Conversation / Message / SendMessageRequest 类型 |
| `views/MessagesView.vue` | 私信页（左侧会话列表 + 右侧聊天窗口 + 输入发送） |
| `router/index.ts` | `/messages` 路由 |
| `AppSidebar.vue` | "私信"菜单项 |
| `PostCard.vue` | 动态卡片"私信"按钮，跳转 `/messages?to={userId}` |
| `UserProfileView.vue` | 用户主页"私信"按钮 |

### 热门与推荐

| 文件 | 说明 |
|------|------|
| `PostService.java` | 热度分计算（likeCount×3 + commentCount×2 + repostCount×5）/ (ageHours + 2)^1.5 |
| `PostService.java` | `getHotPosts()` — Redis ZSET `hot:posts` 倒序 + MySQL 回查分页 |
| `PostService.java` | `updateHotScore()` — 发帖/点赞/评论后更新热度分，帖子删除/隐藏时移除 |
| `LikeService.java` | like/unlike 后调用 `postService.updateHotScore()` |
| `CommentService.java` | create/delete 后调用 `postService.updateHotScore()` |
| `PostController.java` | `GET /posts/hot` — 热门动态接口 |
| `api/post.ts` | `getHotPostsApi()` |
| `views/HotView.vue` | 热门动态页（按热度排序列表 + 分页加载） |
| `router/index.ts` | `/hot` 路由 |
| `AppSidebar.vue` | "热门"菜单项（TrendCharts 图标） |

---

## 通用模块

**后端**
| 文件 | 说明 |
|------|------|
| `common/Result.java` | 统一响应体 `Result<T>` |
| `common/PageResult.java` | 分页响应体 |
| `common/ErrorCode.java` | 错误码枚举（含 TOO_MANY_REQUESTS） |
| `common/BusinessException.java` | 业务异常 |
| `common/handler/GlobalExceptionHandler.java` | 全局异常处理（含 429 限流） |
| `config/PasswordEncoderConfig.java` | BCrypt 配置 |
| `config/WebConfig.java` | CORS 配置 |
| `application.yml` | 主配置 |

**前端**
| 文件 | 说明 |
|------|------|
| `api/request.ts` | Axios 封装（拦截器：Token 注入/401 自动刷新/错误处理） |
| `types/api.ts` | ApiResult / PageResult 类型 |
| `types/user.ts` | User / UpdateProfileRequest 类型 |
| `components/layout/MainLayout.vue` | 主布局（Header + Sidebar + Content） |
| `components/layout/AppHeader.vue` | 顶栏（站名 + 用户信息 + 退出） |
| `components/layout/AppSidebar.vue` | 侧栏（首页/发现/个人设置/私信/热门） |
| `router/index.ts` | 路由配置 + 守卫 |
