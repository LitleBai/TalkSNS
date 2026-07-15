export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}

export interface PageQuery {
  page?: number
  pageSize?: number
}

export * from './api'
export * from './auth'
export * from './user'
export * from './post'
export * from './comment'
export * from './message'
