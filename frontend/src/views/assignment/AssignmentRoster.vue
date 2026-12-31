<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { gradeAssignment, listAssignmentRoster, type AssignmentRosterItem } from '@/api/assignment'
import { getErrorMessage } from '@/api/http'
import { showAssignmentTime } from './assignmentPresentation'

const props = defineProps<{ assignmentId: number }>()
const size = 10
const page = ref(1)
const total = ref(0)
const rows = ref<AssignmentRosterItem[]>([])
const loading = ref(true)
const error = ref('')
const selected = ref<AssignmentRosterItem | null>(null)
const visible = ref(false)
const score = ref('')
const comment = ref('')
const gradeError = ref('')
const saving = ref(false)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await listAssignmentRoster(props.assignmentId, page.value, size)
    rows.value = result.items
    total.value = result.total
  } catch (failure) {
    error.value = getErrorMessage(failure)
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function goToPage(next: number) {
  if (loading.value || page.value === next) return
  page.value = next
  void load()
}

function open(item: AssignmentRosterItem) {
  if (item.submissionId === null) return
  selected.value = item
  score.value = item.score === null ? '' : String(item.score)
  comment.value = item.comment ?? ''
  gradeError.value = ''
  visible.value = true
}

async function grade() {
  if (!selected.value || !visible.value || saving.value) return
  const value = score.value.trim()
  gradeError.value = ''
  if (!/^\d{1,3}$/.test(value) || Number(value) > 100) {
    gradeError.value = '请输入 0–100 的整数分数'
    return
  }
  if (comment.value.length > 1000) {
    gradeError.value = '评语最多 1000 个字符'
    return
  }

  saving.value = true
  try {
    await gradeAssignment(props.assignmentId, selected.value.studentId, Number(value), comment.value.trim() || null)
    visible.value = false
    ElMessage.success('批改结果已保存')
    await load()
  } catch (failure) {
    gradeError.value = getErrorMessage(failure)
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="assignment-panel assignment-stack" aria-labelledby="assignment-roster-heading">
    <div class="assignment-header">
      <h3 id="assignment-roster-heading">提交名单与批改</h3>
      <ElButton :disabled="loading" @click="load">刷新名单</ElButton>
    </div>
    <div v-if="error" class="assignment-stack">
      <ElAlert :title="error" type="error" :closable="false" show-icon />
      <div><ElButton @click="load">重试名单</ElButton></div>
    </div>
    <div v-else v-loading="loading" :aria-busy="loading">
      <ElTable :data="rows" row-key="studentId" stripe>
        <ElTableColumn label="学生" min-width="136">
          <template #default="{ row }">{{ row.studentName }}<span v-if="!row.enrolled">（已离班）</span></template>
        </ElTableColumn>
        <ElTableColumn prop="studentNo" label="学号" min-width="115" show-overflow-tooltip />
        <ElTableColumn label="提交" width="92">
          <template #default="{ row }"><ElTag :type="row.submissionId === null ? 'info' : 'success'">{{ row.submissionId === null ? '未交' : '已交' }}</ElTag></template>
        </ElTableColumn>
        <ElTableColumn label="提交时间" min-width="168">
          <template #default="{ row }">{{ showAssignmentTime(row.submittedAt) }}</template>
        </ElTableColumn>
        <ElTableColumn label="分数" width="80">
          <template #default="{ row }">{{ row.score ?? '—' }}</template>
        </ElTableColumn>
        <ElTableColumn prop="comment" label="评语" min-width="125" show-overflow-tooltip />
        <ElTableColumn label="操作" width="82">
          <template #default="{ row }">
            <ElButton v-if="row.submissionId !== null" link type="primary" @click="open(row)">{{ row.score === null ? '批改' : '改分' }}</ElButton>
            <span v-else class="assignment-muted">—</span>
          </template>
        </ElTableColumn>
        <template #empty>
          <span v-if="loading">正在加载名单…</span>
          <ElEmpty v-else :image-size="64" description="暂无学生或历史提交" />
        </template>
      </ElTable>
      <div v-if="total" class="assignment-pagination">
        <span class="assignment-muted">共 {{ total }} 人（含过去提交的离班学生）</span>
        <ElPagination v-if="total > size" :current-page="page" :page-size="size" :total="total"
          :disabled="loading" layout="prev, pager, next" @current-change="goToPage" />
      </div>
    </div>

    <ElDialog v-model="visible" :title="`批改作业 · ${selected?.studentName ?? ''}`" width="min(92vw, 610px)"
      :close-on-click-modal="false" :close-on-press-escape="!saving" :show-close="!saving">
      <form v-if="selected" class="assignment-stack" aria-label="作业批改" :aria-busy="saving" @submit.prevent="grade">
        <div class="assignment-field">
          <strong>提交内容</strong>
          <p class="assignment-text">{{ selected.content }}</p>
          <span class="assignment-muted">提交时间：{{ showAssignmentTime(selected.submittedAt) }}</span>
        </div>
        <div class="assignment-field">
          <label for="assignment-grade-score">分数（0–100 整数）</label>
          <ElInput id="assignment-grade-score" v-model="score" inputmode="numeric" :maxlength="3" :disabled="saving" />
        </div>
        <div class="assignment-field">
          <label for="assignment-grade-comment">评语（选填）</label>
          <ElInput id="assignment-grade-comment" v-model="comment" type="textarea" :rows="4" :maxlength="1000"
            :disabled="saving" show-word-limit />
        </div>
        <ElAlert v-if="gradeError" :title="gradeError" type="error" :closable="false" show-icon />
        <div class="assignment-actions assignment-dialog-footer">
          <ElButton :disabled="saving" @click="visible = false">取消</ElButton>
          <ElButton type="primary" native-type="submit" :loading="saving">保存批改</ElButton>
        </div>
      </form>
    </ElDialog>
  </section>
</template>
