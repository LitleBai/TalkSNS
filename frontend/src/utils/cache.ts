/**
 * 前端请求缓存 — 内存 Map + TTL，仅缓存动态数据（帖子、评论）的 API 响应
 */
interface CacheEntry {
  data: unknown
  expireAt: number
}

const store = new Map<string, CacheEntry>()

/** 默认 TTL（毫秒），与后端 Redis TTL 对齐 */
export const TTL = {
  POST_DETAIL: 10 * 60 * 1000,  // 10 分钟
  POST_LIST: 5 * 60 * 1000,    // 5 分钟
  COMMENT: 3 * 60 * 1000,      // 3 分钟
}

function buildKey(prefix: string, ...parts: (string | number)[]): string {
  return prefix + parts.join(':')
}

export function cacheGet<T>(key: string): T | null {
  const entry = store.get(key)
  if (!entry) return null
  if (Date.now() > entry.expireAt) {
    store.delete(key)
    return null
  }
  return entry.data as T
}

export function cacheSet(key: string, data: unknown, ttlMs: number): void {
  store.set(key, { data, expireAt: Date.now() + ttlMs })
}

/** 按前缀清除一批缓存 */
export function cacheDeleteByPrefix(prefix: string): void {
  for (const key of store.keys()) {
    if (key.startsWith(prefix)) store.delete(key)
  }
}

// ── 预置 Key 构建器 ──

export const CacheKeys = {
  /** post:detail:{id} */
  postDetail: (id: number) => buildKey('post:detail:', id),
  /** post:timeline:{page}:{pageSize} */
  postTimeline: (page: number, pageSize: number) => buildKey('post:timeline:', page, pageSize),
  /** post:user:{userId}:{page}:{pageSize} */
  postUser: (userId: number, page: number, pageSize: number) => buildKey('post:user:', userId, page, pageSize),
  /** comment:post:{postId}:{page}:{pageSize} */
  commentPost: (postId: number, page: number, pageSize: number) => buildKey('comment:post:', postId, page, pageSize),
  /** comment:reply:{commentId}:{page}:{pageSize} */
  commentReply: (commentId: number, page: number, pageSize: number) => buildKey('comment:reply:', commentId, page, pageSize),
}