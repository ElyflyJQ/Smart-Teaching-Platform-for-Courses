<!--
  作用：题型列表页（成员 C，教师可用）。按课程、关键词筛选题型，弹窗新建和编辑题型，进入题型下的题库管理。
-->
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ElButton, ElDialog, ElInput, ElMessage, ElMessageBox, ElOption, ElSelect, ElTag } from 'element-plus'
import {
  answerModeLabels,
  answerModeOptions,
  createType,
  deleteType,
  listCourses,
  listTypes,
  updateType,
  type AnswerMode,
  type QuestionTypeItem,
} from '@/api/question'
import { getErrorMessage } from '@/api/http'

const types = ref<QuestionTypeItem[]>([])
import { api } from '@/api/http'
const courseOptions = ref<{id:number;name:string}[]>([])
const selectedCourse = ref<number>()
const courses = ref<string[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const filters = reactive({ courseName: '', keyword: '' })
const form = reactive<{ courseName: string; name: string; answerMode: AnswerMode; description: string }>({
  courseName: '',
  name: '',
  answerMode: 'SINGLE_CHOICE',
  description: '',
})

async function loadTypes() {
  loading.value = true
  try {
    types.value = await listTypes(filters.courseName || undefined, filters.keyword || undefined)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

async function loadCourses() {
  try {
    courses.value = await listCourses()
    courseOptions.value = await api.get('/knowledge/courses')
  } catch {
    // 课程下拉加载失败不影响题型列表展示。
  }
}

function resetFilters() {
  filters.courseName = ''
  filters.keyword = ''
  loadTypes()
}

function openCreate() {
  editingId.value = null
  selectedCourse.value = courseOptions.value.find(c=>c.name===filters.courseName)?.id
  form.name = ''
  form.answerMode = 'SINGLE_CHOICE'
  form.description = ''
  dialogVisible.value = true
}

function openEdit(item: QuestionTypeItem) {
  editingId.value = item.id
  selectedCourse.value = item.courseId
  form.name = item.name
  form.answerMode = item.answerMode
  form.description = item.description ?? ''
  dialogVisible.value = true
}

async function submitForm() {
  const courseName = courseOptions.value.find(c=>c.id===selectedCourse.value)?.name
  const name = form.name.trim()
  if (!courseName) {
    ElMessage.warning('请输入或选择课程名称')
    return
  }
  if (!name) {
    ElMessage.warning('请输入题型名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      courseName, courseId:selectedCourse.value,
      name,
      answerMode: form.answerMode,
      description: form.description.trim() || null,
    }
    if (editingId.value) {
      await updateType(editingId.value, payload)
      ElMessage.success('题型已更新')
    } else {
      await createType(payload)
      ElMessage.success('题型创建成功')
    }
    dialogVisible.value = false
    await Promise.all([loadTypes(), loadCourses()])
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    saving.value = false
  }
}

async function removeType(item: QuestionTypeItem) {
  try {
    await ElMessageBox.confirm(`确定删除题型“${item.name}”吗？题型下还有题库时不能删除。`, '删除题型', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await deleteType(item.id)
    ElMessage.success('题型已删除')
    await loadTypes()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  }
}

onMounted(async () => {
  await Promise.all([loadTypes(), loadCourses()])
})
</script>

<template>
  <section class="type-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / QUESTION BANK</p>
        <h2>题型和题库管理</h2>
        <p class="lead">先按课程建题型（决定作答方式），再在题型下建题库、录入题目。教师仅显示本人创建的题型，管理员可查看全部题型。</p>
      </div>
      <ElButton type="primary" size="large" @click="openCreate">＋ 新建题型</ElButton>
    </header>

    <form class="filters" @submit.prevent="loadTypes">
      <ElSelect v-model="filters.courseName" placeholder="按课程筛选" clearable style="width: 100%">
        <ElOption v-for="course in courses" :key="course" :label="course" :value="course" />
      </ElSelect>
      <ElInput v-model="filters.keyword" placeholder="搜索题型名称或说明" clearable />
      <ElButton type="primary" native-type="submit" :loading="loading">查询</ElButton>
      <ElButton @click="resetFilters">重置</ElButton>
    </form>

    <div v-loading="loading" class="table-card">
      <table v-if="types.length">
        <thead>
          <tr>
            <th>课程</th>
            <th>题型名称</th>
            <th>作答方式</th>
            <th>说明</th>
            <th>题库数</th>
            <th>题目数</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in types" :key="item.id">
            <td>{{ item.courseName }}</td>
            <td><strong>{{ item.name }}</strong></td>
            <td><ElTag size="small" effect="plain">{{ answerModeLabels[item.answerMode] }}</ElTag></td>
            <td class="desc">{{ item.description || '—' }}</td>
            <td><span class="count-pill">{{ item.bankCount }}</span></td>
            <td><span class="count-pill">{{ item.questionCount }}</span></td>
            <td class="actions">
              <RouterLink class="detail-link" :to="{ name: 'question-banks', params: { typeId: item.id } }">题库管理 →</RouterLink>
              <button type="button" class="link-button" @click="openEdit(item)">编辑</button>
              <button type="button" class="link-button danger" @click="removeType(item)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else-if="!loading" class="empty">
        <div class="empty-mark">题</div>
        <h3>还没有题型</h3>
        <p>先新建一个题型，比如“软件工程 - 单选题”，再往下建题库和录题。</p>
        <ElButton type="primary" @click="openCreate">新建第一个题型</ElButton>
      </div>
    </div>

    <ElDialog v-model="dialogVisible" :title="editingId ? '编辑题型' : '新建题型'" width="560px" destroy-on-close>
      <form class="form" @submit.prevent="submitForm">
        <label class="field">
          <span>课程名称 <i>*</i></span>
          <ElSelect
            v-model="selectedCourse"
            filterable
            placeholder="选择课程"
            style="width: 100%"
          >
            <ElOption v-for="course in courseOptions" :key="course.id" :label="course.name+' · #'+course.id" :value="course.id" />
          </ElSelect>
          <small>课程名称来自课程管理模块；教师只能选择本人负责的课程，管理员可选择全部课程。</small>
        </label>
        <label class="field">
          <span>题型名称 <i>*</i></span>
          <ElInput v-model="form.name" maxlength="50" placeholder="例如 单选题、多选题、判断题、填空题、简答题" />
        </label>
        <label class="field">
          <span>作答方式 <i>*</i></span>
          <ElSelect v-model="form.answerMode" style="width: 100%">
            <ElOption v-for="option in answerModeOptions" :key="option.value" :label="option.label" :value="option.value" />
          </ElSelect>
          <small>作答方式决定题目的录入格式和考试时的自动判分方式；题型下已有题库后不能再改。</small>
        </label>
        <label class="field">
          <span>说明</span>
          <ElInput v-model="form.description" type="textarea" :rows="2" maxlength="255" show-word-limit placeholder="可选，简单说明该题型的用途" />
        </label>
      </form>
      <template #footer>
        <ElButton @click="dialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="saving" @click="submitForm">{{ editingId ? '保存修改' : '创建题型' }}</ElButton>
      </template>
    </ElDialog>
  </section>
</template>

<style scoped>
.type-page { display: flex; flex-direction: column; gap: 20px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 720px; margin: 8px 0 0; color: var(--muted); }
.filters { display: grid; grid-template-columns: 1fr 1.2fr auto auto; gap: 10px; padding: 16px; background: #fff; border: 1px solid var(--line); border-radius: 12px; }
.table-card { min-height: 160px; padding: 6px 18px; overflow-x: auto; background: rgba(255,255,255,.92); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 11px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
td { padding: 13px 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; vertical-align: middle; }
tbody tr:last-child td { border-bottom: 0; }
td strong { color: var(--navy); }
td.desc { max-width: 220px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.count-pill { padding: 2px 9px; font-size: 11px; font-weight: 700; color: #1a7188; background: #e8f5f8; border-radius: 999px; }
.actions { white-space: nowrap; }
.detail-link { font-size: 12px; font-weight: 700; color: #177b96; }
.link-button { padding: 3px 6px; margin-left: 6px; font-size: 12px; color: #365d77; cursor: pointer; background: transparent; border: 0; border-radius: 6px; }
.link-button:hover { background: #e6f0f7; }
.link-button.danger { color: #b45345; }
.link-button.danger:hover { background: #fbeae7; }
.empty { display: grid; padding: 46px 20px; text-align: center; place-items: center; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.empty h3 { margin: 0; color: var(--navy); }
.empty p { margin: 6px 0 16px; font-size: 13px; color: var(--muted); }
.field { display: block; margin-bottom: 16px; }
.field > span { display: block; margin-bottom: 7px; font-size: 12px; font-weight: 700; color: #3b5264; }
.field i { font-style: normal; color: #c25c4a; }
.field small { display: block; margin-top: 6px; font-size: 11px; color: #8a979f; }
@media (max-width: 800px) { .page-head { flex-direction: column; } .filters { grid-template-columns: 1fr 1fr; } }
</style>
