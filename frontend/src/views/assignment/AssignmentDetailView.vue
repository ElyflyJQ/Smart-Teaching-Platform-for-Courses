<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAssignmentDetail, submitAssignment, type AssignmentDetail } from '@/api/assignment'
import { getErrorMessage } from '@/api/http'
import AssignmentEditorDialog from './AssignmentEditorDialog.vue'
import AssignmentRoster from './AssignmentRoster.vue'
import AssignmentStatusTag from './AssignmentStatusTag.vue'
import { showAssignmentTime } from './assignmentPresentation'

const props = defineProps<{ assignmentId: number | null; teacher: boolean }>()
const detail = ref<AssignmentDetail | null>(null)
const loading = ref(true)
const error = ref('')
const submitError = ref('')
const editorOpen = ref(false)
const saving = ref(false)
const content = ref('')
const inputReady = ref(false)

async function load() {
  if (props.assignmentId === null) {
    loading.value = false
    error.value = '作业 ID 无效，请返回列表重新选择'
    return
  }
  loading.value = true
  error.value = ''
  try {
    const fresh = await getAssignmentDetail(props.assignmentId)
    if (!inputReady.value || content.value === (detail.value?.mySubmission?.content ?? '')) {
      content.value = fresh.mySubmission?.content ?? ''
    }
    inputReady.value = true
    detail.value = fresh
  } catch (failure) {
    detail.value = null
    error.value = getErrorMessage(failure)
  } finally {
    loading.value = false
  }
}

async function submit() {
  const current = detail.value
  if (saving.value || loading.value || props.teacher || !current || current.assignment.status !== 'IN_PROGRESS') return
  const text = content.value.trim()
  submitError.value = ''
  if (!text || text.length > 10000) {
    submitError.value = '请填写提交内容（1–10000 字符）'
    return
  }
  saving.value = true
  try {
    const saved = await submitAssignment(current.assignment.id, text)
    const alreadySubmitted = current.mySubmission !== null
    detail.value = {
      ...current, mySubmission: saved,
      assignment: {
        ...current.assignment, mySubmitted: true,
        submittedCount: current.assignment.submittedCount + (alreadySubmitted ? 0 : 1),
      },
    }
    content.value = saved.content
    ElMessage.success(alreadySubmitted ? '已保存新的提交版本' : '作业已提交')
  } catch (failure) {
    submitError.value = getErrorMessage(failure)
  } finally {
    saving.value = false
  }
}

function updated(result: AssignmentDetail) {
  detail.value = result
  editorOpen.value = false
  ElMessage.success('作业已更新')
}

onMounted(load)
</script>

<template>
  <section class="assignment-page" aria-labelledby="assignment-detail-heading">
    <header class="assignment-header">
      <div>
        <RouterLink class="assignment-link" :to="{ name: 'assignment-shell' }">返回作业列表</RouterLink>
        <h2 id="assignment-detail-heading">{{ detail?.assignment.title ?? '作业详情' }}</h2>
      </div>
      <div v-if="detail" class="assignment-actions">
        <ElButton :disabled="saving || loading" @click="load">刷新状态</ElButton>
        <ElButton v-if="teacher" :disabled="loading" type="primary" @click="editorOpen = true">编辑作业</ElButton>
        <RouterLink v-if="!loading" class="assignment-link"
          :to="{ name: 'ai-shell', query: { assignmentId: detail.assignment.id } }">用 AI 助教解析作业</RouterLink>
      </div>
    </header>

    <p v-if="loading" role="status">正在加载作业…</p>
    <div v-else-if="error" class="assignment-panel assignment-stack">
      <ElAlert :title="error" type="error" :closable="false" show-icon />
      <div v-if="assignmentId !== null"><ElButton @click="load">重试</ElButton></div>
    </div>
    <template v-else-if="detail">
      <section class="assignment-panel assignment-stack">
        <div class="assignment-actions">
          <AssignmentStatusTag :status="detail.assignment.status" />
          <span>{{ detail.assignment.courseName }} / {{ detail.assignment.className }}</span>
          <span class="assignment-muted">已提交 / 总人数：{{ detail.assignment.submittedCount }} / {{ detail.assignment.studentCount }}</span>
        </div>
        <div class="assignment-times assignment-muted">
          <span>开始：{{ showAssignmentTime(detail.assignment.startAt) }}</span>
          <span>截止：{{ showAssignmentTime(detail.assignment.deadline) }}（北京时间）</span>
        </div>
        <h3>作业要求</h3>
        <div v-for="chapter in detail.knowledge" :key="chapter.id">
          {{ chapter.name }}　<ElTag v-for="point in chapter.points" :key="point.id" :title="point.description">{{ point.name }}</ElTag>
        </div>
        <p class="assignment-text">{{ detail.requirement }}</p>
      </section>
      <AssignmentRoster v-if="teacher" :key="`${detail.assignment.id}:${detail.assignment.classId}`"
        :assignment-id="detail.assignment.id" />
      <section v-else class="assignment-panel assignment-stack">
        <h3>我的提交</h3>
        <p v-if="detail.mySubmission" class="assignment-muted">上次提交：{{ showAssignmentTime(detail.mySubmission.submittedAt) }}</p>
        <form v-if="detail.assignment.status === 'IN_PROGRESS'" class="assignment-stack" aria-label="文本作业提交"
          :aria-busy="saving" @submit.prevent="submit">
          <div class="assignment-field">
            <label for="assignment-student-content">文本作答（必填）</label>
            <ElInput id="assignment-student-content" v-model="content" type="textarea" :rows="7"
              :maxlength="10000" :disabled="saving" show-word-limit />
          </div>
          <span v-if="detail.mySubmission" class="assignment-muted">重新提交会覆盖上一版内容，并清除旧批改结果。</span>
          <ElAlert v-if="submitError" :title="submitError" type="error" :closable="false" show-icon />
          <div><ElButton type="primary" native-type="submit" :loading="saving">{{ detail.mySubmission ? '重新提交' : '提交作业' }}</ElButton></div>
        </form>
        <template v-else>
          <p class="assignment-muted">{{ detail.assignment.status === 'CLOSED' ? '作业已截止，无法提交或修改。' : '作业尚未开始。' }}</p>
          <p v-if="detail.mySubmission" class="assignment-text">{{ detail.mySubmission.content }}</p>
        </template>
        <template v-if="detail.mySubmission">
          <ElDivider />
          <h3>批改结果</h3>
          <template v-if="detail.mySubmission.score !== null">
            <p>得分：<strong>{{ detail.mySubmission.score }} / 100</strong></p>
            <p class="assignment-text">评语：{{ detail.mySubmission.comment ?? '未填写' }}</p>
            <p class="assignment-muted">批改时间：{{ showAssignmentTime(detail.mySubmission.gradedAt) }}</p>
          </template>
          <p v-else class="assignment-muted">已提交，等待老师批改。</p>
        </template>
      </section>
    </template>

    <AssignmentEditorDialog v-if="editorOpen" :assignment-id="assignmentId" @close="editorOpen = false" @saved="updated" />
  </section>
</template>
