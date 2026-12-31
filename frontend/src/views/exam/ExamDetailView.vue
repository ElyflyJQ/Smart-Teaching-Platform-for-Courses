<!--
  作用：考试详情与批阅页（成员 C，教师可用）。展示考试基本信息、试卷题目和交卷列表，弹窗查看学生答卷并给主观题打分。
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  ElButton,
  ElDialog,
  ElInputNumber,
  ElMessage,
  ElTag,
} from 'element-plus'
import {
  examStatusLabels,
  getExam,
  getSubmission,
  gradeSubmission,
  listSubmissions,
  submissionStatusLabels,
  type ExamDetail,
  type ExamStatus,
  type GradeItem,
  type SubmissionDetail,
  type SubmissionListItem,
} from '@/api/exam'
import { answerModeLabels, difficultyLabels } from '@/api/question'
import { getErrorMessage } from '@/api/http'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const examId = computed(() => Number(route.params.id))

const detail = ref<ExamDetail | null>(null)
const submissions = ref<SubmissionListItem[]>([])
const loading = ref(false)
const subLoading = ref(false)

const dialogVisible = ref(false)
const currentSubmission = ref<SubmissionDetail | null>(null)
const scores = reactive<Record<number, number | undefined>>({})
const grading = ref(false)

const statusTagTypes: Record<ExamStatus, 'info' | 'success' | 'danger'> = {
  NOT_STARTED: 'info',
  IN_PROGRESS: 'success',
  ENDED: 'danger',
}

const subjectiveAnswers = computed(() =>
  (currentSubmission.value?.answers ?? []).filter((answer) => answer.answerMode === 'SUBJECTIVE'),
)

function answerTypeTag(answerMode: string): string {
  return answerModeLabels[answerMode as keyof typeof answerModeLabels] ?? answerMode
}

async function loadExam() {
  try {
    detail.value = await getExam(examId.value)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  }
}

async function loadSubmissions() {
  try {
    submissions.value = await listSubmissions(examId.value)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  }
}

async function refresh() {
  if (!Number.isFinite(examId.value)) return
  loading.value = true
  try {
    await Promise.all([loadExam(), loadSubmissions()])
  } finally {
    loading.value = false
  }
}

async function openGrading(item: SubmissionListItem) {
  dialogVisible.value = true
  subLoading.value = true
  currentSubmission.value = null
  for (const key of Object.keys(scores)) {
    delete scores[Number(key)]
  }
  try {
    const submission = await getSubmission(item.id)
    currentSubmission.value = submission
    for (const answer of submission.answers) {
      if (answer.answerMode === 'SUBJECTIVE') {
        scores[answer.answerId] = answer.earnedScore ?? undefined
      }
    }
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
    dialogVisible.value = false
  } finally {
    subLoading.value = false
  }
}

async function submitGrade() {
  const submission = currentSubmission.value
  if (!submission) return
  const items: GradeItem[] = []
  for (const answer of subjectiveAnswers.value) {
    const value = scores[answer.answerId]
    if (value === undefined || value === null) continue
    if (value < 0 || value > answer.fullScore) {
      ElMessage.warning(`第 ${submission.answers.indexOf(answer) + 1} 题得分必须在 0 到 ${answer.fullScore} 之间`)
      return
    }
    items.push({ answerId: answer.answerId, score: value })
  }
  if (!items.length) {
    ElMessage.warning('请先给至少一道主观题打分')
    return
  }
  grading.value = true
  try {
    const updated = await gradeSubmission(submission.id, items)
    currentSubmission.value = updated
    for (const answer of updated.answers) {
      if (answer.answerMode === 'SUBJECTIVE') {
        scores[answer.answerId] = answer.earnedScore ?? undefined
      }
    }
    if (updated.status === 'GRADED') {
      ElMessage.success('批阅完成，成绩已出')
    } else {
      ElMessage.success('批阅已保存，还有主观题待批改')
    }
    await refresh()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    grading.value = false
  }
}

onMounted(refresh)
</script>

<template>
  <section v-loading="loading" class="detail-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / EXAM</p>
        <h2>{{ detail?.name || '考试详情' }}</h2>
        <p class="back"><RouterLink to="/modules/exam">← 返回考试列表</RouterLink></p>
      </div>
      <div v-if="detail" class="head-actions">
        <ElButton v-if="detail.canModify" @click="$router.push({ name: 'exam-edit', params: { id: detail.id } })">编辑考试</ElButton>
        <ElButton type="primary" @click="$router.push({ name: 'exam-analysis', params: { id: detail.id } })">结果分析 →</ElButton>
      </div>
    </header>

    <template v-if="detail">
      <div class="info-card">
        <div class="info-grid">
          <div class="info"><span>课程</span><strong>{{ detail.courseName }}</strong></div>
          <div class="info"><span>状态</span><ElTag :type="statusTagTypes[detail.status]" effect="plain">{{ examStatusLabels[detail.status] }}</ElTag></div>
          <div class="info"><span>时长</span><strong>{{ detail.durationMinutes }} 分钟</strong></div>
          <div class="info"><span>题目 / 总分</span><strong>{{ detail.questions.length }} 题 / {{ detail.totalScore }} 分</strong></div>
          <div class="info"><span>学生 / 已交卷</span><strong>{{ detail.studentCount }} 人 / {{ detail.submittedCount }} 人</strong></div>
          <div class="info wide"><span>考试时间</span><strong>{{ formatDateTime(detail.startTime) }} ~ {{ formatDateTime(detail.endTime) }}</strong></div>
          <div class="info wide">
            <span>参加班级</span>
            <div class="class-tags">
              <ElTag v-for="item in detail.classes" :key="item.id" size="small" effect="plain">{{ item.grade }} {{ item.name }}（{{ item.studentCount }} 人）</ElTag>
            </div>
          </div>
        </div>
      </div>

      <section class="block">
        <div class="block-head">
          <h3>试卷题目</h3>
          <span class="block-note">共 {{ detail.questions.length }} 题，合计 {{ detail.totalScore }} 分</span>
        </div>
        <div class="question-list">
          <article v-for="(question, index) in detail.questions" :key="question.questionId" class="question-item">
            <div class="question-head">
              <span class="q-index">{{ index + 1 }}</span>
              <ElTag size="small" effect="plain">{{ answerModeLabels[question.answerMode] }}</ElTag>
              <ElTag size="small" :type="question.difficulty === 'HARD' ? 'danger' : question.difficulty === 'MEDIUM' ? 'warning' : 'success'" effect="plain">{{ difficultyLabels[question.difficulty] }}</ElTag>
              <span class="q-score">{{ question.score }} 分</span>
              <span class="q-bank">{{ question.typeName }} / {{ question.bankName }}</span>
            </div>
            <p class="q-stem">{{ question.stem }}</p>
            <ul v-if="question.options.length" class="q-options">
              <li v-for="option in question.options" :key="option.key"><b>{{ option.key }}.</b> {{ option.content }}</li>
            </ul>
            <p class="q-line"><span>答案：</span>{{ question.answer }}</p>
            <p v-if="question.analysis" class="q-line"><span>解析：</span>{{ question.analysis }}</p>
          </article>
        </div>
      </section>

      <section class="block">
        <div class="block-head">
          <h3>学生交卷与批阅</h3>
          <span class="block-note">已交卷 {{ submissions.length }} 份，客观题已自动判分，主观题需教师打分</span>
        </div>
        <div v-if="submissions.length" class="table-card">
          <table>
            <thead>
              <tr>
                <th>学号</th>
                <th>姓名</th>
                <th>状态</th>
                <th>客观分</th>
                <th>主观分</th>
                <th>总分</th>
                <th>待批主观题</th>
                <th>交卷时间</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in submissions" :key="item.id">
                <td>{{ item.studentNo }}</td>
                <td><strong>{{ item.studentName }}</strong></td>
                <td>
                  <ElTag size="small" :type="item.status === 'GRADED' ? 'success' : 'warning'" effect="plain">{{ submissionStatusLabels[item.status] }}</ElTag>
                </td>
                <td>{{ item.objectiveScore }}</td>
                <td>{{ item.subjectiveScore }}</td>
                <td><strong class="score">{{ item.totalScore }}</strong></td>
                <td>
                  <span v-if="item.pendingSubjectiveCount > 0" class="count-pill pending">{{ item.pendingSubjectiveCount }}</span>
                  <span v-else class="muted">—</span>
                </td>
                <td class="time">{{ formatDateTime(item.submittedAt) }}</td>
                <td><button type="button" class="link-button" @click="openGrading(item)">{{ item.status === 'GRADED' ? '查看 / 复核' : '查看 / 批阅' }}</button></td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else class="empty">
          <div class="empty-mark">卷</div>
          <h3>还没有学生交卷</h3>
          <p>学生进入作答并交卷后会出现在这里，客观题当场出分，主观题标记为待批阅。</p>
        </div>
      </section>
    </template>

    <ElDialog v-model="dialogVisible" :title="currentSubmission ? `${currentSubmission.studentName}（${currentSubmission.studentNo}）的答卷` : '学生答卷'" width="860px" top="5vh" destroy-on-close>
      <div v-loading="subLoading" class="grading-body">
        <template v-if="currentSubmission">
          <div class="grade-summary">
            <div class="summary-item"><span>状态</span><ElTag size="small" :type="currentSubmission.status === 'GRADED' ? 'success' : 'warning'" effect="plain">{{ submissionStatusLabels[currentSubmission.status] }}</ElTag></div>
            <div class="summary-item"><span>客观分</span><strong>{{ currentSubmission.objectiveScore }}</strong></div>
            <div class="summary-item"><span>主观分</span><strong>{{ currentSubmission.subjectiveScore }}</strong></div>
            <div class="summary-item"><span>总分</span><strong class="score">{{ currentSubmission.totalScore }}</strong></div>
            <div class="summary-item"><span>交卷时间</span><strong>{{ formatDateTime(currentSubmission.submittedAt) }}</strong></div>
            <div v-if="currentSubmission.gradedAt" class="summary-item"><span>出分时间</span><strong>{{ formatDateTime(currentSubmission.gradedAt) }}</strong></div>
          </div>

          <article v-for="(answer, index) in currentSubmission.answers" :key="answer.answerId" class="answer-item">
            <div class="question-head">
              <span class="q-index">{{ index + 1 }}</span>
              <ElTag size="small" effect="plain">{{ answerTypeTag(answer.answerMode) }}</ElTag>
              <span class="q-score">{{ answer.fullScore }} 分</span>
              <template v-if="answer.answerMode === 'SUBJECTIVE'">
                <ElTag v-if="answer.pending" size="small" type="warning" effect="plain">待批阅</ElTag>
                <ElTag v-else size="small" type="success" effect="plain">已得分 {{ answer.earnedScore }}</ElTag>
              </template>
              <template v-else>
                <ElTag v-if="answer.isCorrect" size="small" type="success" effect="plain">回答正确 +{{ answer.earnedScore }}</ElTag>
                <ElTag v-else size="small" type="danger" effect="plain">回答错误 +{{ answer.earnedScore ?? 0 }}</ElTag>
              </template>
            </div>
            <p class="q-stem">{{ answer.stem }}</p>
            <ul v-if="answer.options.length" class="q-options">
              <li v-for="option in answer.options" :key="option.key"><b>{{ option.key }}.</b> {{ option.content }}</li>
            </ul>
            <div class="answer-lines">
              <p><span>学生答案：</span><em class="my-answer">{{ answer.myAnswer || '（未作答）' }}</em></p>
              <p><span>{{ answer.answerMode === 'SUBJECTIVE' ? '参考答案：' : '正确答案：' }}</span>{{ answer.correctAnswer || '—' }}</p>
              <p v-if="answer.analysis"><span>解析：</span>{{ answer.analysis }}</p>
            </div>
            <div v-if="answer.answerMode === 'SUBJECTIVE'" class="grade-row">
              <span>批阅打分</span>
              <ElInputNumber
                v-model="scores[answer.answerId]"
                :min="0"
                :max="answer.fullScore"
                :step="0.5"
                :precision="2"
                size="small"
                controls-position="right"
                style="width: 120px"
              />
              <span class="grade-full">/ {{ answer.fullScore }} 分</span>
              <small>留空表示暂不批改，全部主观题打分后自动出分。</small>
            </div>
          </article>
        </template>
      </div>
      <template #footer>
        <ElButton @click="dialogVisible = false">关闭</ElButton>
        <ElButton
          v-if="currentSubmission && subjectiveAnswers.length"
          type="primary"
          :loading="grading"
          @click="submitGrade"
        >
          {{ currentSubmission.status === 'GRADED' ? '保存复核分数' : '保存批阅' }}
        </ElButton>
      </template>
    </ElDialog>
  </section>
</template>

<style scoped>
.detail-page { display: flex; flex-direction: column; gap: 20px; min-height: 200px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.head-actions { display: flex; gap: 10px; flex-shrink: 0; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.back { margin: 10px 0 0; font-size: 12px; }
.back a { color: #177b96; font-weight: 700; }
.info-card { padding: 18px 22px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
.info-grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 14px 18px; }
.info { display: flex; flex-direction: column; gap: 4px; align-items: flex-start; }
.info.wide { grid-column: span 2; }
.info span { font-size: 11px; color: #8a979f; }
.info strong { font-size: 13px; color: var(--navy); }
.class-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.block { padding: 18px 20px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
.block-head { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; margin-bottom: 14px; }
.block-head h3 { margin: 0; font-size: 15px; color: var(--navy); }
.block-note { font-size: 11px; color: #8a979f; }
.question-list { display: flex; flex-direction: column; gap: 12px; }
.question-item, .answer-item { padding: 14px 16px; background: #fafcfe; border: 1px solid #e4edf3; border-radius: 11px; }
.question-head { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; margin-bottom: 8px; }
.q-index { display: grid; width: 24px; height: 24px; font-size: 12px; font-weight: 800; color: #fff; place-items: center; background: #1c6d8a; border-radius: 7px; }
.q-score { font-size: 12px; font-weight: 700; color: #177b96; }
.q-bank { margin-left: auto; font-size: 11px; color: #8a979f; }
.q-stem { margin: 0 0 6px; font-size: 13px; font-weight: 600; color: var(--navy); line-height: 1.6; white-space: pre-wrap; }
.q-options { display: flex; flex-direction: column; gap: 3px; margin: 0 0 6px; padding: 0; list-style: none; font-size: 12px; color: #3d566a; }
.q-line { margin: 2px 0 0; font-size: 12px; color: #3d566a; line-height: 1.6; }
.q-line span { font-weight: 700; color: #2b667d; }
.table-card { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 11px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
td { padding: 12px 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; vertical-align: middle; }
tbody tr:last-child td { border-bottom: 0; }
td strong { color: var(--navy); }
td.time { white-space: nowrap; font-size: 12px; }
.score { color: #177b96; font-size: 14px; }
.muted { font-size: 12px; color: #8a979f; }
.count-pill { padding: 2px 9px; font-size: 11px; font-weight: 700; border-radius: 999px; }
.count-pill.pending { color: #8a5a12; background: #fbf0dd; }
.link-button { padding: 3px 6px; font-size: 12px; font-weight: 700; color: #177b96; cursor: pointer; background: transparent; border: 0; border-radius: 6px; }
.link-button:hover { background: #e6f0f7; }
.empty { display: grid; padding: 36px 20px; text-align: center; place-items: center; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.empty h3 { margin: 0; color: var(--navy); }
.empty p { margin: 6px 0 0; font-size: 13px; color: var(--muted); }
.grading-body { display: flex; flex-direction: column; gap: 12px; min-height: 120px; max-height: 68vh; overflow-y: auto; padding-right: 4px; }
.grade-summary { display: flex; flex-wrap: wrap; gap: 10px 22px; padding: 12px 16px; background: #f3f8fb; border-radius: 10px; }
.summary-item { display: flex; gap: 8px; align-items: center; font-size: 12px; color: #3d566a; }
.summary-item span { color: #8a979f; }
.summary-item strong { color: var(--navy); }
.answer-lines { display: flex; flex-direction: column; gap: 3px; margin-top: 6px; font-size: 12px; color: #3d566a; line-height: 1.6; }
.answer-lines p { margin: 0; }
.answer-lines span { font-weight: 700; color: #2b667d; }
.my-answer { font-style: normal; color: #173b57; white-space: pre-wrap; }
.grade-row { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-top: 10px; padding-top: 10px; border-top: 1px dashed #d6e1ea; }
.grade-row > span { font-size: 12px; font-weight: 700; color: #3b5264; }
.grade-full { font-size: 12px; color: #647789; }
.grade-row small { font-size: 11px; color: #8a979f; }
@media (max-width: 800px) { .page-head { flex-direction: column; } .info-grid { grid-template-columns: 1fr 1fr; } .info.wide { grid-column: span 2; } }
</style>
