/**
 * 个人信息与教师选项 API（成员 A）。
 *
 * 作用：封装 /api/users/me** 与 /api/users/teachers，供个人中心和创建班级页面使用。
 */
import { api } from '@/api/http'
import type { UserProfile } from '@/api/auth'

export interface TeacherOption {
  id: number
  username: string
  realName: string
}

export interface UpdateProfilePayload {
  realName: string
  email?: string
  phone?: string
}

export interface ChangePasswordPayload {
  oldPassword: string
  newPassword: string
}

export function getMe() {
  return api.get<UserProfile>('/users/me')
}

export function updateMe(payload: UpdateProfilePayload) {
  return api.put<UserProfile>('/users/me', payload)
}

export function changePassword(payload: ChangePasswordPayload) {
  return api.put<null>('/users/me/password', payload)
}

export function listTeachers() {
  return api.get<TeacherOption[]>('/users/teachers')
}

