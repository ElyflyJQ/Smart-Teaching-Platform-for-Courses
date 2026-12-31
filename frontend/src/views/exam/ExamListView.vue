<!--
  作用：考试列表页（成员 C）。教师查看和管理自己创建的考试；学生查看自己班级的考试并进入作答或查看成绩。
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ElButton, ElInput, ElMessage, ElMessageBox, ElOption, ElSelect, ElTag } from 'element-plus'
import {
  deleteExam,
  examStatusLabels,
  listExams,
  listStudentExams,
  submissionStatusLabels,
  type ExamListItem,
  type ExamStatus,
  type StudentExamItem,
} from '@/api/exam'
import { getErrorMessage } from '@/api/http'
import { formatDateTime } from '@/utils/format'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const isStudent = computed(() => auth.role === 'STUDENT')

const exams = ref<ExamListItem[]>([])
const studentExams = ref<StudentExamItem[]>([])
const loading = ref(false)
const filters = reactive<{ courseName: string; status: ExamStatus | ''; keyword: string }>({
  courseName: '',
  status: '',
  keyword: '',
})

const statusOptions: ExamStatus[] = ['NOT_STARTED', 'IN_PROGRESS', 'ENDED']
const statusTagTypes: Record<ExamStatus, 'info' | 'success' | 'danger'> = {
  NOT_STARTED: 'info',
  IN_PROGRESS: 'success',
  ENDED: 'danger',
}

function isModifiable(item: ExamListItem): boolean {
  return item.status === 'NOT_STARTED' && item.submittedCount === 0
}

async function loadExams() {
  loading.value = true
  try {
    if (isStudent.value) {
      studentExams.value = await listStudentExams()
    } else {
      exams.value = await listExams({
        courseName: filters.courseName || undefined,
        status: filters.status || undefined,
        keyword: filters.keyword || undefined,
      })
    }
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.courseName = ''
  filters.status = ''
  filters.keyword = ''
  loadExams()
}

async function removeExam(item: ExamListItem) {
  try {
    await ElMessageBox.confirm(`确定删除考试“${item.name}”吗？删除后学生将不能再看到这场考试。`, '删除考试', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await deleteExam(item.id)
    ElMessage.success('考试已删除')
    await loadExams()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  }
}

onMounted(loadExams)
</script>

<template>
  <section class="exam-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / EXAM</p>
        <h2>考试管理</h2>
        <p v-if="isStudent" class="lead">这里列出你所在班级的考试。进行中的考试可以进入作答，交卷后客观题自动判分，主观题等教师批阅。</p>
        <p v-else class="lead">创建考试时设置时长、起止时间、班级和题目。学生交卷后客观题自动判分，主观题在“详情/批阅”里打分，出分后可在“结果分析”查看统计。</p>
      </div>
      <ElButton v-if="!isStudent" type="primary" size="large" @click="$router.push({ name: 'exam-create' })">＋ 创建考试</ElButton>
    </header>

    <form v-if="!isStudent" class="filters" @submit.prevent="loadExams">
      <ElInput v-model="filters.courseName" placeholder="按课程筛选" clearable />
      <ElSelect v-model="filters.status" placeholder="按状态筛选" clearable style="width: 100%">
        <ElOption v-for="status in statusOptions" :key="status" :label="examStatusLabels[status]" :value="status" />
      </ElSelect>
      <ElInput v-model="filters.keyword" placeholder="搜索考试名称" clearable />
      <ElButton type="primary" native-type="submit" :loading="loading">查询</ElButton>
      <ElButton @click="resetFilters">重置</ElButton>
    </form>

    <div v-loading="loading" class="table-card">
      <template v-if="isStudent">
        <table v-if="studentExams.length">
          <thead>
            <tr>
              <th>考试名称</th>
              <th>课程</th>
              <th>考试时间</th>
              <th>时长</th>
              <th>题数 / 总分</th>
              <th>状态</th>
              <th>我的成绩</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in studentExams" :key="item.id">
              <td><strong>{{ item.name }}</strong></td>
              <td>{{ item.courseName }}</td>
              <td class="time">{{ formatDateTime(item.startTime) }} ~ {{ formatDateTime(item.endTime) }}</td>
              <td>{{ item.durationMinutes }} 分钟</td>
              <td>{{ item.questionCount }} 题 / {{ item.totalScore }} 分</td>
              <td><ElTag size="small" :type="statusTagTypes[item.status]" effect="plain">{{ examStatusLabels[item.status] }}</ElTag></td>
              <td>
                <template v-if="item.submissionStatus === 'GRADED'">
                  <strong class="score">{{ item.myTotalScore ?? '—' }} 分</strong>
                </template>
                <ElTag v-else-if="item.submissionStatus === 'SUBMITTED'" size="small" type="warning" effect="plain">{{ submissionStatusLabels.SUBMITTED }}</ElTag>
                <span v-else class="muted">—</span>
              </td>
              <td class="actions">
                <RouterLink v-if="item.canTake && !item.submissionStatus" class="detail-link" :to="{ name: 'exam-take', params: { id: item.id } }">进入作答 →</RouterLink>
                <RouterLink v-else-if="item.submissionStatus" class="detail-link" :to="{ name: 'exam-result', params: { id: item.id } }">
                  {{ item.submissionStatus === 'GRADED' ? '查看成绩 →' : '查看作答 →' }}
                </RouterLink>
                <span v-else class="muted">{{ item.status === 'NOT_STARTED' ? '未到开始时间' : item.status === 'ENDED' ? '已结束' : '不在考试班级' }}</span>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-else-if="!loading" class="empty">
          <div class="empty-mark">考</div>
          <h3>暂时没有考试</h3>
          <p>教师发布你所在班级的考试后会显示在这里。</p>
        </div>
      </template>

      <template v-else>
        <table v-if="exams.length">
          <thead>
            <tr>
              <th>考试名称</th>
              <th>课程</th>
              <th>班级</th>
              <th>考试时间</th>
              <th>时长</th>
              <th>题数 / 总分</th>
              <th>状态</th>
              <th>交卷 / 已出分</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in exams" :key="item.id">
              <td><strong>{{ item.name }}</strong></td>
              <td>{{ item.courseName }}</td>
              <td class="classes">{{ item.classNames.join('、') || '—' }}</td>
              <td class="time">{{ formatDateTime(item.startTime) }} ~ {{ formatDateTime(item.endTime) }}</td>
              <td>{{ item.durationMinutes }} 分钟</td>
              <td>{{ item.questionCount }} 题 / {{ item.totalScore }} 分</td>
              <td><ElTag size="small" :type="statusTagTypes[item.status]" effect="plain">{{ examStatusLabels[item.status] }}</ElTag></td>
              <td><span class="count-pill">{{ item.submittedCount }} / {{ item.studentCount }}</span><span class="count-pill graded">{{ item.gradedCount }} 已出分</span></td>
              <td class="actions">
                <RouterLink class="detail-link" :to="{ name: 'exam-detail', params: { id: item.id } }">详情/批阅 →</RouterLink>
                <RouterLink class="detail-link" :to="{ name: 'exam-analysis', params: { id: item.id } }">分析</RouterLink>
                <template v-if="isModifiable(item)">
                  <button type="button" class="link-button" @click="$router.push({ name: 'exam-edit', params: { id: item.id } })">编辑</button>
                  <button type="button" class="link-button danger" @click="removeExam(item)">删除</button>
                </template>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-else-if="!loading" class="empty">
          <div class="empty-mark">考</div>
          <h3>还没有考试</h3>
          <p>创建考试时关联你教的班级，并从自己的题库里挑选题目组卷。</p>
          <ElButton type="primary" @click="$router.push({ name: 'exam-create' })">创建第一场考试</ElButton>
        </div>
      </template>
    </div>
  </section>
</template>

<style scoped>
.exam-page { display: flex; flex-direction: column; gap: 20px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 740px; margin: 8px 0 0; color: var(--muted); }
.filters { display: grid; grid-template-columns: 1fr 1fr 1.2fr auto auto; gap: 10px; padding: 16px; background: #fff; border: 1px solid var(--line); border-radius: 12px; }
.table-card { min-height: 160px; padding: 6px 18px; overflow-x: auto; background: rgba(255,255,255,.92); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 11px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
td { padding: 13px 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; vertical-align: middle; }
tbody tr:last-child td { border-bottom: 0; }
td strong { color: var(--navy); }
td.time { white-space: nowrap; font-size: 12px; }
td.classes { max-width: 180px; }
.count-pill { padding: 2px 9px; font-size: 11px; font-weight: 700; color: #1a7188; background: #e8f5f8; border-radius: 999px; }
.count-pill.graded { margin-left: 4px; color: #4a6b3f; background: #edf5e8; }
.score { color: #177b96; font-size: 14px; }
.muted { font-size: 12px; color: #8a979f; }
.actions { white-space: nowrap; }
.detail-link { font-size: 12px; font-weight: 700; color: #177b96; }
.detail-link + .detail-link { margin-left: 8px; }
.link-button { padding: 3px 6px; margin-left: 6px; font-size: 12px; color: #365d77; cursor: pointer; background: transparent; border: 0; border-radius: 6px; }
.link-button:hover { background: #e6f0f7; }
.link-button.danger { color: #b45345; }
.link-button.danger:hover { background: #fbeae7; }
.empty { display: grid; padding: 46px 20px; text-align: center; place-items: center; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.empty h3 { margin: 0; color: var(--navy); }
.empty p { margin: 6px 0 16px; font-size: 13px; color: var(--muted); }
@media (max-width: 800px) { .page-head { flex-direction: column; } .filters { grid-template-columns: 1fr 1fr; } .filters :deep(.el-input:nth-child(3)) { grid-column: 1 / -1; } }
</style>
