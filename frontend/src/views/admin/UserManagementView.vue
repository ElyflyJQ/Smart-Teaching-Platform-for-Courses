<!--
  作用：管理员用户管理页（成员 A，仅 ADMIN）。
  支持分页搜索、角色/状态筛选、查看详情、编辑姓名与联系方式、启用/停用、重置密码为默认密码 123456。
-->
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  ElButton,
  ElDialog,
  ElInput,
  ElMessage,
  ElMessageBox,
  ElOption,
  ElPagination,
  ElSelect,
  ElTag,
} from 'element-plus'
import {
  getAdminUser,
  listAdminUsers,
  resetAdminUserPassword,
  updateAdminUser,
  updateAdminUserStatus,
  type AdminUser,
  type ResetPasswordResult,
} from '@/api/admin'
import type { Role } from '@/api/auth'
import { getErrorMessage } from '@/api/http'
import { roleLabels } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const users = ref<AdminUser[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const filters = reactive<{ keyword: string; role: Role | ''; status: '' | 0 | 1 }>({
  keyword: '',
  role: '',
  status: '',
})

const detailVisible = ref(false)
const detailUser = ref<AdminUser | null>(null)
const detailLoading = ref(false)

const editVisible = ref(false)
const savingEdit = ref(false)
const editForm = reactive({ id: 0, username: '', realName: '', email: '', phone: '' })

const resetVisible = ref(false)
const resettingId = ref<number | null>(null)
const resetResult = ref<ResetPasswordResult | null>(null)

async function loadUsers() {
  loading.value = true
  try {
    const result = await listAdminUsers({
      page: page.value,
      size: size.value,
      keyword: filters.keyword.trim() || undefined,
      role: filters.role || undefined,
      status: filters.status === '' ? undefined : filters.status,
    })
    users.value = result.items
    total.value = result.total
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  loadUsers()
}

function resetFilters() {
  filters.keyword = ''
  filters.role = ''
  filters.status = ''
  search()
}

function handleSizeChange() {
  page.value = 1
  loadUsers()
}

function handlePageChange() {
  loadUsers()
}

function roleTagType(role: Role): 'danger' | 'warning' | 'info' {
  if (role === 'ADMIN') return 'danger'
  if (role === 'TEACHER') return 'warning'
  return 'info'
}

function statusTagType(status: number): 'success' | 'info' {
  return status === 1 ? 'success' : 'info'
}

async function openDetail(user: AdminUser) {
  detailVisible.value = true
  detailUser.value = user
  detailLoading.value = true
  try {
    detailUser.value = await getAdminUser(user.id)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    detailLoading.value = false
  }
}

function openEdit(user: AdminUser) {
  editForm.id = user.id
  editForm.username = user.username
  editForm.realName = user.realName
  editForm.email = user.email ?? ''
  editForm.phone = user.phone ?? ''
  editVisible.value = true
}

async function submitEdit() {
  if (!editForm.realName.trim()) {
    ElMessage.warning('真实姓名不能为空')
    return
  }
  savingEdit.value = true
  try {
    await updateAdminUser(editForm.id, {
      realName: editForm.realName.trim(),
      email: editForm.email.trim() || undefined,
      phone: editForm.phone.trim() || undefined,
    })
    ElMessage.success(`已更新用户 ${editForm.username} 的资料`)
    editVisible.value = false
    await loadUsers()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    savingEdit.value = false
  }
}

async function handleToggleStatus(user: AdminUser) {
  const nextStatus: 0 | 1 = user.status === 1 ? 0 : 1
  const action = nextStatus === 0 ? '停用' : '启用'
  const extra = nextStatus === 0 ? '停用后该用户的旧登录令牌也会立即失效。' : '启用后该用户可以重新登录。'
  try {
    await ElMessageBox.confirm(
      `确定${action}“${user.realName}（${user.username}）”吗？${extra}`,
      `${action}账号`,
      { type: 'warning', confirmButtonText: `确认${action}`, cancelButtonText: '取消' },
    )
    await updateAdminUserStatus(user.id, nextStatus)
    ElMessage.success(`已${action}账号 ${user.username}`)
    await loadUsers()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  }
}

async function handleResetPassword(user: AdminUser) {
  try {
    await ElMessageBox.confirm(
      `确定重置“${user.realName}（${user.username}）”的密码为默认密码 123456 吗？旧密码会立即失效，请提醒用户登录后尽快修改。`,
      '重置用户密码',
      { type: 'warning', confirmButtonText: '确认重置', cancelButtonText: '取消' },
    )
    resettingId.value = user.id
    resetResult.value = await resetAdminUserPassword(user.id)
    resetVisible.value = true
    await loadUsers()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  } finally {
    resettingId.value = null
  }
}

async function copyPassword() {
  if (!resetResult.value) return
  try {
    await navigator.clipboard.writeText(resetResult.value.newPassword)
    ElMessage.success('新密码已复制到剪贴板')
  } catch {
    ElMessage.info('请手动选中并复制新密码')
  }
}

onMounted(loadUsers)
</script>

<template>
  <section class="user-admin-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER A / ADMIN USER MANAGEMENT</p>
        <h2>用户管理</h2>
        <p class="lead">查看平台账号、维护基本资料、启用或停用账号，并将忘记密码的用户重置为默认密码 123456。</p>
      </div>
      <div class="total-badge"><strong>{{ total }}</strong><span>个账号</span></div>
    </header>

    <div class="rules-note">
      <span class="note-label">权限边界</span>
      <p>仅管理员可进入。可修改姓名/邮箱/手机号、状态与密码；不提供物理删除、用户名/学号或角色修改，避免破坏班级与业务数据。</p>
    </div>

    <form class="filters" @submit.prevent="search">
      <ElInput v-model="filters.keyword" clearable size="large" placeholder="搜索用户名、真实姓名或学号" />
      <ElSelect v-model="filters.role" size="large" placeholder="全部角色">
        <ElOption label="全部角色" value="" />
        <ElOption label="管理员 ADMIN" value="ADMIN" />
        <ElOption label="教师 TEACHER" value="TEACHER" />
        <ElOption label="学生 STUDENT" value="STUDENT" />
      </ElSelect>
      <ElSelect v-model="filters.status" size="large" placeholder="全部状态">
        <ElOption label="全部状态" value="" />
        <ElOption label="启用" :value="1" />
        <ElOption label="停用" :value="0" />
      </ElSelect>
      <ElButton type="primary" size="large" native-type="submit" :loading="loading">查询</ElButton>
      <ElButton size="large" @click="resetFilters">重置</ElButton>
    </form>

    <article v-loading="loading" class="table-card">
      <div v-if="users.length" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>用户</th>
              <th>角色</th>
              <th>学号</th>
              <th>联系方式</th>
              <th>状态</th>
              <th>最近登录</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="user in users" :key="user.id" :class="{ disabled: user.status !== 1 }">
              <td class="id-cell">#{{ user.id }}</td>
              <td>
                <strong>{{ user.realName }}</strong>
                <small>@{{ user.username }}</small>
              </td>
              <td><ElTag :type="roleTagType(user.role)" effect="plain">{{ roleLabels[user.role] }}</ElTag></td>
              <td class="mono">{{ user.studentNo || '—' }}</td>
              <td class="contact-cell">
                <span>{{ user.email || '—' }}</span>
                <small v-if="user.phone">{{ user.phone }}</small>
              </td>
              <td><ElTag :type="statusTagType(user.status)" effect="light">{{ user.status === 1 ? '启用' : '停用' }}</ElTag></td>
              <td>{{ formatDateTime(user.lastLoginAt) }}</td>
              <td class="actions">
                <button type="button" class="text-action" @click="openDetail(user)">详情</button>
                <button type="button" class="text-action" @click="openEdit(user)">编辑</button>
                <button type="button" class="text-action" :disabled="resettingId === user.id" @click="handleResetPassword(user)">
                  {{ resettingId === user.id ? '重置中…' : '重置密码' }}
                </button>
                <button
                  v-if="user.role !== 'ADMIN'"
                  type="button"
                  class="text-action"
                  :class="user.status === 1 ? 'danger' : 'success'"
                  @click="handleToggleStatus(user)"
                >{{ user.status === 1 ? '停用' : '启用' }}</button>
                <span v-else class="locked-hint">管理员不可停用</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-else-if="!loading" class="empty">
        <h3>没有找到符合条件的用户</h3>
        <p>尝试清空搜索条件或重置筛选。</p>
      </div>
      <div class="pager">
        <ElPagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[5, 10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </article>

    <ElDialog v-model="detailVisible" title="用户详情" width="580px">
      <div v-loading="detailLoading" class="detail-grid">
        <template v-if="detailUser">
          <div><span>用户 ID</span><strong>#{{ detailUser.id }}</strong></div>
          <div><span>登录用户名</span><strong>{{ detailUser.username }}</strong></div>
          <div><span>真实姓名</span><strong>{{ detailUser.realName }}</strong></div>
          <div><span>角色</span><strong>{{ roleLabels[detailUser.role] }} · {{ detailUser.role }}</strong></div>
          <div><span>学号</span><strong>{{ detailUser.studentNo || '—' }}</strong></div>
          <div><span>状态</span><strong>{{ detailUser.status === 1 ? '启用' : '停用' }}</strong></div>
          <div><span>邮箱</span><strong>{{ detailUser.email || '—' }}</strong></div>
          <div><span>手机号</span><strong>{{ detailUser.phone || '—' }}</strong></div>
          <div><span>最近登录</span><strong>{{ formatDateTime(detailUser.lastLoginAt) }}</strong></div>
          <div><span>注册时间</span><strong>{{ formatDateTime(detailUser.createdAt) }}</strong></div>
          <div><span>最近更新</span><strong>{{ formatDateTime(detailUser.updatedAt) }}</strong></div>
        </template>
      </div>
      <template #footer><ElButton @click="detailVisible = false">关闭</ElButton></template>
    </ElDialog>

    <ElDialog v-model="editVisible" title="编辑用户基本资料" width="540px">
      <form class="edit-form" @submit.prevent="submitEdit">
        <label class="field"><span>登录用户名</span><ElInput :model-value="editForm.username" size="large" disabled /></label>
        <label class="field"><span>真实姓名 <i>*</i></span><ElInput v-model="editForm.realName" size="large" maxlength="50" /></label>
        <label class="field"><span>邮箱</span><ElInput v-model="editForm.email" size="large" maxlength="100" placeholder="留空保存将移除邮箱" /></label>
        <label class="field"><span>手机号</span><ElInput v-model="editForm.phone" size="large" maxlength="20" placeholder="留空保存将移除手机号" /></label>
        <p class="form-note">角色、学号、用户名不能在此修改；如需调整请由管理员评估数据影响。</p>
      </form>
      <template #footer>
        <ElButton @click="editVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="savingEdit" @click="submitEdit">保存资料</ElButton>
      </template>
    </ElDialog>

    <ElDialog v-model="resetVisible" title="密码已重置" width="500px">
      <template v-if="resetResult">
        <div class="reset-box">
          <p>用户 <strong>{{ resetResult.username }}</strong> 的密码已重置为默认密码 <strong>123456</strong>，旧密码立即失效。请提醒用户登录后尽快修改。</p>
          <div class="password-row"><code>{{ resetResult.newPassword }}</code><ElButton type="primary" plain @click="copyPassword">复制密码</ElButton></div>
          <p class="form-note">不要把密码发在公开群里；用户登录后应尽快在个人中心自行修改。</p>
        </div>
      </template>
      <template #footer><ElButton @click="resetVisible = false">我已保存</ElButton></template>
    </ElDialog>
  </section>
</template>

<style scoped>
.user-admin-page { display: flex; flex-direction: column; gap: 20px; }
.page-head { display: flex; align-items: center; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 690px; margin: 8px 0 0; color: var(--muted); }
.total-badge { display: grid; flex: 0 0 108px; width: 108px; height: 82px; place-content: center; text-align: center; background: linear-gradient(145deg, #1a6c88, #163b56); border-radius: 15px 5px 15px 5px; box-shadow: 0 11px 24px rgba(23,59,87,.18); }
.total-badge strong { font-size: 28px; line-height: 1.05; color: #93e3df; }
.total-badge span { margin-top: 2px; font-size: 10px; color: #c2dce8; }
.rules-note { display: flex; gap: 13px; align-items: flex-start; padding: 13px 17px; background: #fff8e9; border: 1px solid #efdfbd; border-radius: 10px; }
.note-label { flex: 0 0 auto; padding: 2px 7px; font-size: 10px; font-weight: 700; color: #805715; background: #ffefd0; border-radius: 4px; }
.rules-note p { margin: 0; font-size: 12px; line-height: 1.7; color: #75603a; }
.filters { display: grid; grid-template-columns: minmax(240px, 1.6fr) 190px 150px auto auto; gap: 10px; padding: 16px; background: #fff; border: 1px solid var(--line); border-radius: 12px; }
.table-card { overflow: hidden; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 30px rgba(31,66,92,.045); }
.table-wrap { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-size: 12.5px; }
th { padding: 12px 14px; font-size: 11px; font-weight: 700; color: #708491; text-align: left; white-space: nowrap; background: #f2f8fb; }
td { padding: 13px 14px; color: #405a6e; border-bottom: 1px solid #e9f0f4; vertical-align: middle; }
tbody tr:last-child td { border-bottom: 0; }
tbody tr.disabled { background: #fafbfc; }
tbody tr.disabled td { color: #8a99a4; }
td strong { display: block; font-size: 13px; color: var(--navy); }
tbody tr.disabled td strong { color: #788b99; }
td small { display: block; margin-top: 2px; font-size: 10px; color: #8293a0; }
.id-cell { color: #93a2ad; font-variant-numeric: tabular-nums; }
.mono { font-family: "Cascadia Code", Consolas, monospace; color: #27657d; }
.contact-cell { max-width: 190px; overflow-wrap: anywhere; }
.actions { white-space: nowrap; }
.text-action { padding: 0; margin-right: 10px; font: inherit; font-size: 12px; color: #1d7f98; cursor: pointer; background: none; border: 0; }
.text-action:hover:not(:disabled) { text-decoration: underline; }
.text-action:disabled { color: #9fb0bc; cursor: wait; }
.text-action.danger { color: #b35a47; }
.text-action.success { color: #1b876a; }
.locked-hint { font-size: 11px; color: #96a4ae; }
.empty { padding: 55px 20px; text-align: center; color: var(--muted); }
.empty h3 { margin: 0; color: var(--navy); }
.empty p { margin: 5px 0 0; font-size: 12px; }
.pager { display: flex; justify-content: flex-end; padding: 15px 18px; border-top: 1px solid #e7eff4; }
.detail-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 1px; overflow: hidden; background: #e3edf3; border: 1px solid #e3edf3; border-radius: 9px; min-height: 120px; }
.detail-grid > div { padding: 12px 15px; background: #fff; }
.detail-grid span { display: block; margin-bottom: 4px; font-size: 10px; color: #8595a0; }
.detail-grid strong { font-size: 13px; color: #304e64; overflow-wrap: anywhere; }
.field { display: block; margin-bottom: 15px; }
.field > span { display: block; margin-bottom: 6px; font-size: 12px; font-weight: 700; color: #3b5264; }
.field i { font-style: normal; color: #c25c4a; }
.form-note { margin: 4px 0 0; font-size: 11px; line-height: 1.7; color: #7b8e9b; }
.reset-box p { margin: 0 0 14px; font-size: 13px; line-height: 1.8; color: #496274; }
.password-row { display: flex; gap: 13px; align-items: center; padding: 14px 16px; margin-bottom: 12px; background: #eff9f6; border: 1px solid #c3e5d8; border-radius: 10px; }
.password-row code { flex: 1; font-family: "Cascadia Code", Consolas, monospace; font-size: 21px; font-weight: 700; letter-spacing: .04em; color: #145e50; user-select: all; }
@media (max-width: 1060px) { .filters { grid-template-columns: 1fr 1fr; } .filters :deep(.el-input:first-child) { grid-column: 1 / -1; } }
@media (max-width: 680px) { .page-head { align-items: flex-start; flex-direction: column; } .filters { grid-template-columns: 1fr; } .filters :deep(.el-input:first-child) { grid-column: auto; } .detail-grid { grid-template-columns: 1fr; } }
</style>
