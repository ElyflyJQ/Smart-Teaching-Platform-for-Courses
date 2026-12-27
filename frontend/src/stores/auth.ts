/**
 * 真实登录态（Pinia，成员 A）。
 *
 * 作用：保存 JWT 与用户安全资料并同步 localStorage；刷新页面后可恢复。
 * 只保存后端返回的 token 和 UserProfile，不保存密码。权限按钮隐藏仅是体验优化，
 * 真正的身份认证和角色授权由后端 Spring Security 完成。
 */
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import type { LoginResponse, Role, UserProfile } from '@/api/auth'
import {
  clearSession as clearStoredSession,
  readToken,
  readUser,
  saveSession as saveStoredSession,
  saveUser as saveStoredUser,
} from '@/utils/session'

export const roleLabels: Record<Role, string> = {
  ADMIN: '管理员',
  TEACHER: '教师',
  STUDENT: '学生',
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(readToken())
  const user = ref<UserProfile | null>(readUser())

  const isAuthenticated = computed(() => Boolean(token.value && user.value))
  const role = computed<Role>(() => user.value?.role ?? 'STUDENT')
  const roleLabel = computed(() => roleLabels[role.value])
  const displayName = computed(() => user.value?.realName || user.value?.username || '未登录')

  /** 登录成功后写入 JWT 与用户资料。 */
  function setSession(loginResponse: LoginResponse) {
    token.value = loginResponse.token
    user.value = loginResponse.user
    saveStoredSession(loginResponse.token, loginResponse.user)
  }

  /** 个人资料更新后同步内存与 localStorage。 */
  function updateUser(profile: UserProfile) {
    user.value = profile
    saveStoredUser(profile)
  }

  /** 主动退出或改密后清理全部本地登录态。 */
  function logout() {
    token.value = null
    user.value = null
    clearStoredSession()
  }

  /** 界面层角色判断辅助；不能替代后端权限校验。 */
  function hasRole(...roles: Role[]): boolean {
    return Boolean(user.value && roles.includes(user.value.role))
  }

  return { token, user, isAuthenticated, role, roleLabel, displayName, setSession, updateUser, logout, hasRole }
})
