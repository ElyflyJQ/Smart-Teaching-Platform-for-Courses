<!--
  作用：学生作答页（成员 C，学生可用）。展示试卷题目、倒计时，按题型给出作答控件，确认后交卷。
-->
<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ElButton, ElCheckbox, ElCheckboxGroup, ElInput, ElMessage, ElMessageBox, ElRadio, ElRadioGroup, ElTag } from 'element-plus'
import { getStudentExam, submitExam, type StudentAnswerPayload, type StudentExamDetail } from '@/api/exam'
import { answerModeLabels } from '@/api/question'
import { getErrorMessage } from '@/api/http'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const examId = computed(() => Number(route.params.id))

const exam = ref<StudentExamDetail | null>(null)
const loading = ref(false)
const submitting = ref(false)
const loadError = ref('')
const textAnswers = reactive<Record<number, string>>({})
const multiAnswers = reactive<Record<number, string[]>>({})
const now = ref(Date.now())
let timer: number | undefined

const remainingSeconds = computed(() => {
  if (!exam.value) return 0
  const end = new Date(exam.value.endTime).getTime()
  if (Number.isNaN(end)) return 0
  return Math.max(0, Math.floor((end - now.value) / 1000))
})

const expired = computed(() => exam.value !== null && remainingSeconds.value <= 0)

const countdownText = computed(() => {
  const total = remainingSeconds.value
  const hours = Math.floor(total / 3600)
  const minutes = Math.floor((total % 3600) / 60)
  const seconds = total % 60
  const pad = (value: number) => String(value).padStart(2, '0')
  return hours > 0 ? `${hours}:${pad(minutes)}:${pad(seconds)}` : `${pad(minutes)}:${pad(seconds)}`
})

function answerTextOf(questionId: number, answerMode: string): string {
  if (answerMode === 'MULTIPLE_CHOICE') {
    const selected = multiAnswers[questionId] ?? []
    return selected.length ? [...selected].sort().join(',') : ''
  }
  return (textAnswers[questionId] ?? '').trim()
}

const answeredCount = computed(() => {
  if (!exam.value) return 0
  return exam.value.questions.filter((question) => answerTextOf(question.questionId, question.answerMode) !== '').length
})

async function load() {
  if (!Number.isFinite(examId.value)) return
  loading.value = true
  try {
    const detail = await getStudentExam(examId.value)
    exam.value = detail
    for (const question of detail.questions) {
      if (question.answerMode === 'MULTIPLE_CHOICE') {
        multiAnswers[question.questionId] = []
      } else {
        textAnswers[question.questionId] = ''
      }
    }
  } catch (error) {
    loadError.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!exam.value || submitting.value) return
  const unanswered = exam.value.questions.length - answeredCount.value
  const tip = unanswered > 0
    ? `还有 ${unanswered} 道题未作答，交卷后不能修改，确定交卷吗？`
    : '确定交卷吗？交卷后不能修改答案。'
  try {
    await ElMessageBox.confirm(tip, '确认交卷', {
      type: 'warning',
      confirmButtonText: '确认交卷',
      cancelButtonText: '再检查一下',
    })
  } catch {
    return
  }
  const payload: StudentAnswerPayload[] = []
  for (const question of exam.value.questions) {
    const text = answerTextOf(question.questionId, question.answerMode)
    if (text) {
      payload.push({ questionId: question.questionId, answerText: text })
    }
  }
  submitting.value = true
  try {
    await submitExam(exam.value.id, payload)
    ElMessage.success('交卷成功')
    await router.replace({ name: 'exam-result', params: { id: exam.value.id } })
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  timer = window.setInterval(() => {
    now.value = Date.now()
  }, 1000)
  load()
})

onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <section v-loading="loading" class="take-page">
    <div v-if="loadError && !exam" class="error-card">
      <div class="empty-mark">考</div>
      <h3>无法进入这场考试</h3>
      <p>{{ loadError }}</p>
      <div class="error-actions">
        <ElButton @click="$router.push('/modules/exam')">返回考试列表</ElButton>
        <ElButton type="primary" @click="$router.replace({ name: 'exam-result', params: { id: examId } })">查看我的作答 / 成绩</ElButton>
      </div>
    </div>

    <template v-else-if="exam">
      <header class="exam-head">
        <div>
          <p class="kicker">MEMBER C / EXAM</p>
          <h2>{{ exam.name }}</h2>
          <p class="lead">
            {{ exam.courseName }} · {{ exam.questions.length }} 题 · 满分 {{ exam.totalScore }} 分 · 时长 {{ exam.durationMinutes }} 分钟
          </p>
          <p class="time">考试时间：{{ formatDateTime(exam.startTime) }} ~ {{ formatDateTime(exam.endTime) }}</p>
        </div>
        <div class="timer" :class="{ danger: remainingSeconds <= 300 }">
          <span>距离考试结束</span>
          <strong>{{ expired ? '已结束' : countdownText }}</strong>
        </div>
      </header>

      <div class="notice">
        已作答 {{ answeredCount }} / {{ exam.questions.length }} 题。客观题交卷后自动判分，主观题等教师批阅后出总分。
      </div>

      <div class="take-body">
        <article v-for="(question, index) in exam.questions" :key="question.questionId" class="question-card">
          <div class="question-head">
            <span class="q-index">{{ index + 1 }}</span>
            <ElTag size="small" effect="plain">{{ answerModeLabels[question.answerMode] }}</ElTag>
            <span class="q-score">{{ question.score }} 分</span>
          </div>
          <p class="q-stem">{{ question.stem }}</p>

          <div class="q-answer">
            <ElRadioGroup v-if="question.answerMode === 'SINGLE_CHOICE'" v-model="textAnswers[question.questionId]" :disabled="expired" class="option-group">
              <ElRadio v-for="option in question.options" :key="option.key" :value="option.key">{{ option.key }}. {{ option.content }}</ElRadio>
            </ElRadioGroup>

            <ElCheckboxGroup v-else-if="question.answerMode === 'MULTIPLE_CHOICE'" v-model="multiAnswers[question.questionId]" :disabled="expired" class="option-group">
              <ElCheckbox v-for="option in question.options" :key="option.key" :value="option.key">{{ option.key }}. {{ option.content }}</ElCheckbox>
            </ElCheckboxGroup>

            <ElRadioGroup v-else-if="question.answerMode === 'TRUE_FALSE'" v-model="textAnswers[question.questionId]" :disabled="expired" class="option-group">
              <ElRadio value="T">正确</ElRadio>
              <ElRadio value="F">错误</ElRadio>
            </ElRadioGroup>

            <ElInput
              v-else-if="question.answerMode === 'FILL_BLANK'"
              v-model="textAnswers[question.questionId]"
              :disabled="expired"
              maxlength="300"
              placeholder="填写答案"
            />

            <ElInput
              v-else
              v-model="textAnswers[question.questionId]"
              type="textarea"
              :rows="4"
              :disabled="expired"
              maxlength="2000"
              show-word-limit
              placeholder="写出你的作答内容，主观题由教师批阅给分"
            />
          </div>
        </article>
      </div>

      <footer class="submit-bar">
        <div class="submit-info">
          <span>已作答 <strong>{{ answeredCount }}</strong> / {{ exam.questions.length }} 题</span>
          <RouterLink to="/modules/exam">返回列表</RouterLink>
        </div>
        <ElButton type="primary" size="large" :loading="submitting" :disabled="expired" @click="submit">
          {{ expired ? '考试已结束' : '交卷' }}
        </ElButton>
      </footer>
    </template>
  </section>
</template>

<style scoped>
.take-page { display: flex; flex-direction: column; gap: 18px; min-height: 200px; padding-bottom: 74px; }
.exam-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(24px, 3vw, 32px); line-height: 1.3; color: var(--navy); }
.lead { margin: 8px 0 0; color: var(--muted); }
.time { margin: 4px 0 0; font-size: 12px; color: #8a979f; }
.timer { display: flex; flex-direction: column; align-items: center; gap: 4px; flex-shrink: 0; min-width: 140px; padding: 14px 18px; background: #fff; border: 1px solid var(--line); border-radius: 13px; }
.timer span { font-size: 11px; color: #8a979f; }
.timer strong { font-size: 26px; line-height: 1; color: #177b96; font-variant-numeric: tabular-nums; }
.timer.danger strong { color: #c25c4a; }
.notice { padding: 11px 16px; font-size: 12px; color: #2b667d; background: #eaf5f9; border: 1px solid #cfe6ee; border-radius: 10px; }
.take-body { display: flex; flex-direction: column; gap: 14px; }
.question-card { padding: 18px 20px; background: rgba(255,255,255,.95); border: 1px solid var(--line); border-radius: 14px; box-shadow: 0 8px 22px rgba(31,66,92,.04); }
.question-head { display: flex; gap: 8px; align-items: center; margin-bottom: 10px; }
.q-index { display: grid; width: 24px; height: 24px; font-size: 12px; font-weight: 800; color: #fff; place-items: center; background: #1c6d8a; border-radius: 7px; }
.q-score { font-size: 12px; font-weight: 700; color: #177b96; }
.q-stem { margin: 0 0 12px; font-size: 14px; font-weight: 600; color: var(--navy); line-height: 1.7; white-space: pre-wrap; }
.option-group { display: flex; flex-direction: column; align-items: flex-start; gap: 6px; }
.option-group :deep(.el-radio), .option-group :deep(.el-checkbox) { height: auto; margin-right: 0; white-space: normal; }
.submit-bar { position: sticky; bottom: 0; z-index: 10; display: flex; align-items: center; justify-content: space-between; gap: 14px; padding: 12px 18px; background: rgba(255,255,255,.96); border: 1px solid var(--line); border-radius: 13px; box-shadow: 0 6px 22px rgba(31,66,92,.12); }
.submit-info { display: flex; gap: 16px; align-items: center; font-size: 12px; color: var(--muted); }
.submit-info strong { color: #177b96; font-size: 15px; }
.submit-info a { color: #177b96; font-weight: 700; }
.error-card { display: grid; padding: 50px 20px; text-align: center; place-items: center; background: rgba(255,255,255,.92); border: 1px dashed #c9dbe7; border-radius: 15px; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.error-card h3 { margin: 0; color: var(--navy); }
.error-card p { margin: 8px 0 18px; font-size: 13px; color: var(--muted); }
.error-actions { display: flex; gap: 10px; }
@media (max-width: 800px) { .exam-head { flex-direction: column; } .timer { flex-direction: row; gap: 10px; } .timer strong { font-size: 20px; } }
</style>
