<!--
  作用：班级详情与学生名单页（成员 A）。
  展示班级基本信息和名单；仅管理员/班主任可添加、移除、批量导入学生。新建学生默认初始密码为 123456。
-->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ElButton, ElDialog, ElInput, ElMessage, ElMessageBox, ElTag } from 'element-plus'
import {
  addStudent,
  getClassDetail,
  importStudents,
  removeStudent,
  type ClassDetail,
  type ImportItem,
  type ImportResult,
} from '@/api/schoolclass'
import { getErrorMessage } from '@/api/http'
import { roleLabels, useAuthStore } from '@/stores/auth'
import { formatDate, formatDateTime } from '@/utils/format'

const route = useRoute()
const auth = useAuthStore()
const classId = Number(route.params.id)
const detail = ref<ClassDetail | null>(null)
const loading = ref(false)
const adding = ref(false)
const studentNo = ref('')
const importVisible = ref(false)
const importText = ref('')
const importing = ref(false)
const importResult = ref<ImportResult | null>(null)

const canManage = computed(() => {
  if (!detail.value || !auth.user) return false
  return auth.role === 'ADMIN' || (auth.role === 'TEACHER' && auth.user.id === detail.value.basic.headTeacherId)
})

async function loadDetail() {
  if (!Number.isFinite(classId)) return
  loading.value = true
  try {
    detail.value = await getClassDetail(classId)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

async function submitAdd() {
  const no = studentNo.value.trim()
  if (!no) {
    ElMessage.warning('请输入学生学号')
    return
  }
  adding.value = true
  try {
    await addStudent(classId, no)
    ElMessage.success('学生已加入班级')
    studentNo.value = ''
    await loadDetail()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    adding.value = false
  }
}

async function submitRemove(studentId: number, name: string) {
  try {
    await ElMessageBox.confirm(`确定将“${name}”移出当前班级吗？该操作只解除班级关系，不删除学生账号。`, '移除学生', {
      type: 'warning',
      confirmButtonText: '确认移除',
      cancelButtonText: '取消',
    })
    await removeStudent(classId, studentId)
    ElMessage.success('学生已从班级移除')
    await loadDetail()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  }
}

function openImport() {
  importText.value = ''
  importResult.value = null
  importVisible.value = true
}

function parseImportText(): ImportItem[] | null {
  const lines = importText.value.split(/\r?\n/).map((line) => line.trim()).filter(Boolean)
  if (!lines.length) {
    ElMessage.warning('请粘贴要导入的学生名单')
    return null
  }
  if (lines.length > 200) {
    ElMessage.warning('单次最多导入200名学生，请分批导入')
    return null
  }
  const items: ImportItem[] = []
  for (let i = 0; i < lines.length; i++) {
    const parts = lines[i].split(/[,，\t]+/).map((part) => part.trim()).filter(Boolean)
    if (parts.length < 2) {
      ElMessage.warning(`第 ${i + 1} 行格式应为：学号,姓名`)
      return null
    }
    items.push({ studentNo: parts[0], realName: parts.slice(1).join('') })
  }
  return items
}

async function submitImport() {
  const items = parseImportText()
  if (!items) return
  importing.value = true
  try {
    importResult.value = await importStudents(classId, items)
    ElMessage.success(`导入完成：成功 ${importResult.value.successCount} 人，失败 ${importResult.value.failureCount} 人`)
    await loadDetail()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    importing.value = false
  }
}

onMounted(loadDetail)
</script>

<template>
  <section v-loading="loading" class="detail-page">
    <RouterLink class="back" to="/modules/schoolclass">← 返回班级列表</RouterLink>

    <template v-if="detail">
      <header class="class-hero">
        <div>
          <p class="kicker">CLASS DETAIL / {{ detail.basic.grade }} · {{ detail.basic.major }}</p>
          <h2>{{ detail.basic.name }}</h2>
          <div class="hero-meta">
            <span>班主任 <b>{{ detail.basic.headTeacherName }}</b></span>
            <span>成立时间 <b>{{ formatDate(detail.basic.foundedAt) }}</b></span>
            <span>当前登录 <b>{{ roleLabels[auth.role] }} · {{ auth.displayName }}</b></span>
          </div>
        </div>
        <div class="count-circle"><strong>{{ detail.basic.studentCount }}</strong><span>学生人数</span></div>
      </header>

      <div v-if="!canManage" class="notice readonly">
        当前账号可以查看本班信息，但只有管理员或本班班主任 {{ detail.basic.headTeacherName }} 可以维护学生名单。
      </div>

      <article class="roster-card">
        <div class="roster-head">
          <div><h3>学生名单</h3><p>共有 {{ detail.students.length }} 名学生；移除学生只解除班级关系。</p></div>
        </div>

        <form v-if="canManage" class="add-row" @submit.prevent="submitAdd">
          <ElInput v-model="studentNo" size="large" maxlength="32" placeholder="输入已存在学生账号的学号，例如 20240001" clearable />
          <ElButton type="primary" native-type="submit" :loading="adding">按学号添加到班级</ElButton>
          <ElButton plain @click="openImport">导入名单并批量建号</ElButton>
        </form>

        <div v-if="detail.students.length" class="table-wrap">
          <table>
            <thead><tr><th>学号</th><th>姓名</th><th>登录用户名</th><th>状态</th><th>加入时间</th><th v-if="canManage">操作</th></tr></thead>
            <tbody>
              <tr v-for="student in detail.students" :key="student.id">
                <td class="mono">{{ student.studentNo || '—' }}</td>
                <td><strong>{{ student.realName }}</strong></td>
                <td>{{ student.username }}</td>
                <td><ElTag :type="student.status === 1 ? 'success' : 'danger'" effect="light">{{ student.status === 1 ? '启用' : '停用' }}</ElTag></td>
                <td>{{ formatDateTime(student.joinedAt) }}</td>
                <td v-if="canManage"><button type="button" class="link-danger" @click="submitRemove(student.id, student.realName)">移除</button></td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else class="empty-roster">
          <p>名单还是空的。</p>
          <span v-if="canManage">可以点击“导入名单并批量建号”一次建立学生账号并加入班级，或按学号添加已有学生。</span>
          <span v-else>等待班主任导入或添加学生。</span>
        </div>
      </article>

      <article class="courses-placeholder">
        <div><span class="placeholder-label">关联课程</span><h3>由成员 B 的课程管理模块接入</h3></div>
        <p>课程与班级的关联表 course_class 属于 B 的模块，当前尚未实现；本页已预留展示区域，不会伪造课程数据。</p>
      </article>
    </template>

    <ElDialog v-model="importVisible" title="导入学生名单并批量建立账号" width="780px" :close-on-click-modal="false">
      <div class="import-intro">
        <p>每行一名学生，格式为 <code>学号,姓名</code>。学号同时作为登录用户名；同一批次中已存在的学号、用户名或格式问题会逐行返回原因。</p>
        <p class="tip">新建学生账号的默认初始密码统一为 <strong>123456</strong>；请告知学生首次登录后尽快在“个人中心”修改密码。</p>
      </div>
      <ElInput v-model="importText" type="textarea" :rows="8" maxlength="12000" show-word-limit placeholder="20240001,张三&#10;20240002,李四&#10;20240003,王五" />

      <div v-if="importResult" class="import-result">
        <div class="result-summary">
          <span>共 {{ importResult.total }} 行</span>
          <ElTag type="success" effect="dark">成功 {{ importResult.successCount }}</ElTag>
          <ElTag :type="importResult.failureCount ? 'danger' : 'info'" effect="dark">失败 {{ importResult.failureCount }}</ElTag>
        </div>
        <div v-if="importResult.successes.length" class="result-block">
          <h4>成功：默认初始密码均为 123456，请提醒学生及时修改</h4>
          <div class="result-table success-table">
            <table><thead><tr><th>学号</th><th>姓名</th><th>用户名</th><th>初始密码</th></tr></thead>
              <tbody><tr v-for="row in importResult.successes" :key="row.username"><td>{{ row.studentNo }}</td><td>{{ row.realName }}</td><td>{{ row.username }}</td><td><code class="password">{{ row.initialPassword }}</code></td></tr></tbody>
            </table>
          </div>
        </div>
        <div v-if="importResult.failures.length" class="result-block">
          <h4>失败：修正后可重新导入这些行</h4>
          <div class="result-table"><table><thead><tr><th>学号</th><th>姓名</th><th>失败原因</th></tr></thead><tbody><tr v-for="row in importResult.failures" :key="row.studentNo + row.realName"><td>{{ row.studentNo }}</td><td>{{ row.realName }}</td><td class="reason">{{ row.reason }}</td></tr></tbody></table></div>
        </div>
      </div>
      <template #footer>
        <ElButton @click="importVisible = false">关闭</ElButton>
        <ElButton type="primary" :loading="importing" @click="submitImport">开始导入</ElButton>
      </template>
    </ElDialog>
  </section>
</template>

<style scoped>
.detail-page { display: flex; flex-direction: column; gap: 19px; min-height: 260px; }
.back { align-self: flex-start; font-size: 12px; font-weight: 700; color: #217e95; }
.class-hero { display: flex; align-items: center; justify-content: space-between; gap: 20px; padding: 28px 32px; color: #eaf4fa; background: radial-gradient(circle at 86% 0%, rgba(84,184,197,.38), transparent 20rem), linear-gradient(120deg, #123852, #0d2d44); border-radius: 17px; box-shadow: 0 16px 40px rgba(20,57,83,.16); }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .13em; color: #72c9d1; }
h2 { margin: 0; font-size: clamp(27px, 3.2vw, 38px); line-height: 1.3; }
.hero-meta { display: flex; flex-wrap: wrap; gap: 20px; margin-top: 13px; font-size: 12px; color: #a9c6d8; }
.hero-meta b { margin-left: 4px; font-weight: 600; color: #eaf4fa; }
.count-circle { display: grid; flex: 0 0 100px; width: 100px; height: 100px; place-content: center; text-align: center; background: rgba(255,255,255,.08); border: 1px solid rgba(142,224,223,.32); border-radius: 50%; }
.count-circle strong { font-size: 33px; line-height: 1; color: #8de2df; }
.count-circle span { margin-top: 4px; font-size: 10px; color: #b7d1df; }
.notice { padding: 12px 16px; font-size: 12px; border-radius: 9px; }
.notice.readonly { color: #6d5521; background: #fff6e4; border: 1px solid #f0dfbd; }
.roster-card { padding: 24px 27px 18px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 30px rgba(31,66,92,.045); }
.roster-head h3 { margin: 0; font-size: 19px; color: var(--navy); }
.roster-head p { margin: 4px 0 0; font-size: 12px; color: var(--muted); }
.add-row { display: grid; grid-template-columns: minmax(240px, 1fr) auto auto; gap: 10px; padding: 16px 0; margin-top: 9px; }
.table-wrap { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; white-space: nowrap; }
td { padding: 12px 10px; color: #3f596d; border-bottom: 1px solid #e8f0f4; }
td strong { color: var(--navy); }
.mono { font-family: "Cascadia Code", Consolas, monospace; color: #256078; }
.link-danger { padding: 2px 0; font-size: 12px; color: #b25744; cursor: pointer; background: none; border: 0; }
.link-danger:hover { text-decoration: underline; }
.empty-roster { padding: 37px 15px 27px; text-align: center; color: var(--muted); }
.empty-roster p { margin: 0 0 4px; font-weight: 700; color: #456174; }
.empty-roster span { font-size: 12px; }
.courses-placeholder { display: flex; gap: 16px; align-items: center; justify-content: space-between; padding: 19px 23px; background: #f4f9fc; border: 1px dashed #bfD4e1; border-radius: 12px; }
.courses-placeholder h3 { margin: 2px 0 0; font-size: 14px; color: #2e536a; }
.courses-placeholder p { max-width: 590px; margin: 0; font-size: 11px; line-height: 1.75; color: var(--muted); }
.placeholder-label { font-size: 9px; font-weight: 800; letter-spacing: .12em; color: #39839a; }
.import-intro { margin-bottom: 14px; font-size: 12px; line-height: 1.75; color: #506777; }
.import-intro p { margin: 0 4px 4px 0; }
.import-intro .tip { color: #8b6321; }
.import-result { margin-top: 18px; }
.result-summary { display: flex; gap: 8px; align-items: center; margin-bottom: 13px; font-size: 12px; color: #546d80; }
.result-block { margin-top: 14px; }
.result-block h4 { margin: 0 0 7px; font-size: 12px; color: #344e62; }
.result-table { max-height: 208px; overflow: auto; border: 1px solid var(--line); border-radius: 8px; }
.result-table table { font-size: 12px; }
.result-table th, .result-table td { padding: 8px 10px; }
.success-table { border-color: #cde5d8; }
.success-table th { background: #eef9f3; }
code { font-family: "Cascadia Code", Consolas, monospace; font-size: 11px; color: #1c7188; }
.password { padding: 2px 6px; font-weight: 700; color: #166356; background: #e1f5ec; border-radius: 4px; user-select: all; }
.reason { color: #ab5343; }
@media (max-width: 800px) { .class-hero { align-items: flex-start; flex-direction: column; } .add-row { grid-template-columns: 1fr; } .courses-placeholder { align-items: flex-start; flex-direction: column; } }
</style>
