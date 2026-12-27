/**
 * 浏览器登录态持久化工具。
 *
 * 作用：只负责 localStorage 中 JWT 与用户安全资料的读写清理，供 auth store 和 HTTP 层共用，
 * 避免 HTTP 层反向依赖 Pinia。此处不保存密码等敏感信息。
 */
import type { UserProfile } from '@/api/auth'

export const TOKEN_KEY = 'course_platform_token'
export const USER_KEY = 'course_platform_user'

export function readToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function readUser(): UserProfile | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as UserProfile
  } catch {
    return null
  }
}

export function saveSession(token: string, user: UserProfile) {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function saveUser(user: UserProfile) {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

