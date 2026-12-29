/**
 * 认证相关 API 类型与请求（成员 A）。
 *
 * 作用：封装教师注册、登录契约；页面只调用这些函数，不直接操作 Axios。
 */
import { api } from '@/api/http'

export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT'

export interface UserProfile {
  id: number
  username: string
  role: Role
  realName: string
  studentNo: string | null
  email: string | null
  phone: string | null
  status: number
  lastLoginAt: string | null
  createdAt: string | null
}

export interface LoginPayload {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  tokenType: string
  expiresInSeconds: number
  user: UserProfile
}

export interface TeacherRegisterPayload {
  username: string
  password: string
  realName: string
  email?: string
  phone?: string
}

/** 登录成功返回 JWT 与用户安全资料。 */
export function login(payload: LoginPayload) {
  return api.post<LoginResponse>('/auth/login', payload)
}

/** 教师自助注册；后端固定创建 TEACHER 角色。 */
export function registerTeacher(payload: TeacherRegisterPayload) {
  return api.post<UserProfile>('/auth/register/teacher', payload)
}

