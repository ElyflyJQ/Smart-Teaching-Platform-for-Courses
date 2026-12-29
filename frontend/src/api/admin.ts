/**
 * 管理员用户管理 API（成员 A）。
 *
 * 作用：封装 /api/admin/users 的分页检索、资料编辑、状态切换与密码重置。
 * 仅 ADMIN 角色可调用；其他角色会被后端返回 403。
 */
import { api } from '@/api/http'
import type { Role } from '@/api/auth'

export interface AdminUser {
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
  updatedAt: string | null
}

export interface AdminUserPage {
  items: AdminUser[]
  total: number
  page: number
  size: number
}

export interface AdminUserQuery {
  page?: number
  size?: number
  keyword?: string
  role?: Role | ''
  status?: number | ''
}

export interface AdminUpdateUserPayload {
  realName: string
  email?: string
  phone?: string
}

export interface ResetPasswordResult {
  userId: number
  username: string
  newPassword: string
}

export function listAdminUsers(query: AdminUserQuery = {}) {
  return api.get<AdminUserPage>('/admin/users', { ...query })
}

export function getAdminUser(userId: number) {
  return api.get<AdminUser>(`/admin/users/${userId}`)
}

export function updateAdminUser(userId: number, payload: AdminUpdateUserPayload) {
  return api.put<AdminUser>(`/admin/users/${userId}`, payload)
}

export function updateAdminUserStatus(userId: number, status: 0 | 1) {
  return api.put<AdminUser>(`/admin/users/${userId}/status`, { status })
}

export function resetAdminUserPassword(userId: number) {
  return api.post<ResetPasswordResult>(`/admin/users/${userId}/reset-password`)
}
