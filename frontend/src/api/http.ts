/**
 * Axios 公共实例与统一请求封装（成员 A）。
 *
 * 作用：
 * - 从 session.ts 读取 JWT，自动附带 Authorization: Bearer <token>；
 * - 把 ApiResponse<T> 解包为 data，错误统一转成可直接展示的 ApiError.message；
 * - 非登录接口遇到 401 时清理本地会话并回到登录页；
 * - 业务页面不直接拼接 URL、不重复处理后端响应外壳。
 */
import axios, { type AxiosRequestConfig } from 'axios'
import { clearSession, readToken } from '@/utils/session'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

/** 前端统一的 API 异常；message 来自后端业务提示或网络错误说明。 */
export class ApiError extends Error {
  status?: number
  code?: number

  constructor(message: string, status?: number, code?: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

const http = axios.create({
  baseURL: '/api',
  timeout: 15_000,
})

http.interceptors.request.use((config) => {
  const token = readToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const url = config.url ?? ''
  try {
    const response = await http.request<ApiResponse<T>>(config)
    const envelope = response.data
    if (envelope.code !== 0) {
      throw new ApiError(envelope.message || '请求失败', response.status, envelope.code)
    }
    return envelope.data
  } catch (error) {
    if (error instanceof ApiError) {
      throw error
    }
    if (axios.isAxiosError(error)) {
      const status = error.response?.status
      const body = error.response?.data as Partial<ApiResponse<unknown>> | undefined
      const message =
        body?.message ||
        (status === 401
          ? '登录已过期，请重新登录'
          : status === 403
            ? '无权执行该操作'
            : error.code === 'ECONNABORTED'
              ? '请求超时，请确认后端服务已启动'
              : '无法连接后端服务，请稍后重试')
      if (status === 401 && !url.startsWith('/auth/')) {
        clearSession()
        if (!window.location.hash.startsWith('#/login')) {
          window.location.hash = '#/login'
          window.location.reload()
        }
      }
      throw new ApiError(message, status, body?.code)
    }
    throw new ApiError(error instanceof Error ? error.message : '未知请求错误')
  }
}

/** 统一请求方法：只返回 ApiResponse.data；失败抛出 ApiError。 */
export const api = {
  get<T>(url: string, params?: Record<string, unknown>) {
    return request<T>({ method: 'GET', url, params })
  },
  post<T>(url: string, data?: unknown) {
    return request<T>({ method: 'POST', url, data })
  },
  put<T>(url: string, data?: unknown) {
    return request<T>({ method: 'PUT', url, data })
  },
  delete<T>(url: string) {
    return request<T>({ method: 'DELETE', url })
  },
}

/** 将未知异常转为可直接 ElMessage 展示的文字。 */
export function getErrorMessage(error: unknown): string {
  return error instanceof Error ? error.message : '操作失败，请稍后重试'
}

export default http

