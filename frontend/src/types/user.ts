export interface User {
  id: number
  username: string
  email: string
  nickname: string
  avatar: string
  bio: string
  gender: number
  location: string
  createdAt: string
  /** 当前登录用户是否关注了该用户 */
  isFollowing?: boolean
  /** 关注数 */
  followingCount?: number
  /** 粉丝数 */
  followerCount?: number
}

export interface UpdateProfileRequest {
  nickname?: string
  bio?: string
  gender?: number
  location?: string
  avatar?: string
}
