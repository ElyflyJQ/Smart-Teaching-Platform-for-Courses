/**
 * 前端登录态外壳（Pinia）。
 *
 * 作用：仅保存界面预览用的角色和显示名，方便查看不同角色的菜单外壳。
 * 这不是认证实现：token 始终为空，不写入密码，也不能作为访问后端资源的凭证。
 * 正式登录、JWT 持久化、过期退出和动态权限由成员 A 在用户模块中替换。
 */
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT'

export const roleLabels: Record<Role, string> = {
  ADMIN: '管理员',
  TEACHER: '教师',
  STUDENT: '学生',
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(null)
  const role = ref<Role>('STUDENT')
  const displayName = ref('外壳预览访客')
  const isPreview = ref(true)
  const roleLabel = computed(() => roleLabels[role.value])

  /** 进入不调用后端的外壳预览；正式认证完成后应删除或替换。 */
  function enterPreview(selectedRole: Role = 'STUDENT') {
    token.value = null
    role.value = selectedRole
    displayName.value = `${roleLabels[selectedRole]} · 外壳预览`
    isPreview.value = true
  }

  /** 退出外壳预览，清空内存中的界面状态。 */
  function logout() {
    token.value = null
    displayName.value = '外壳预览访客'
    isPreview.value = true
  }

  return { token, role, displayName, isPreview, roleLabel, enterPreview, logout }
})

