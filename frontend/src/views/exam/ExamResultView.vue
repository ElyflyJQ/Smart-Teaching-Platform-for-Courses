<!--
  作用：学生查看考试结果页（成员 C，学生可用）。展示分数概况和逐题对照，待教师批阅完成前只显示客观题得分。
-->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ElButton, ElMessage, ElTag } from 'element-plus'
import { getStudentResult, submissionStatusLabels, type ExamResult } from '@/api/exam'
import { answerModeLabels } from '@/api/question'
import { getErrorMessage } from '@/api/http'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const examId = computed(() => Number(route.params.id))
const result = ref<ExamResult | null>(null)
const loading = ref(false)
const loadError = ref('')

const graded = computed(() => result.value?.status === 'GRADED')

async function load() {
  if (!Number.isFinite(examId.value)) return
  loading.value = true
  try {
    result.value = await getStudentResult(examId.value)
  } catch (error) {
    loadError.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section v-loading="loading" class="result-page">
    <div v-if="loadError && !result" class="error-card">
      <div class="empty-mark">绩</div>
      <h3>暂无成绩</h3>
      <p>{{ loadError }}</p>
      <ElButton @click="$router.push('/modules/exam')">返回考试列表</ElButton>
    </div>

    <template v-else-if="result">
      <header class="page-head">
        <div>
          <p class="kicker">MEMBER C / EXAM</p>
          <h2>{{ result.examName }} · 我的成绩</h2>
          <p class="lead">{{ result.courseName }} · 交卷时间 {{ formatDateTime(result.submittedAt) }}<template v-if="result.gradedAt"> · 出分时间 {{ formatDateTime(result.gradedAt) }}</template></p>
          <p class="back"><RouterLink to="/modules/exam">← 返回考试列表</RouterLink></p>
        </div>
        <div class="score-card" :class="{ pending: !graded }">
          <span v-if="graded">总分（满分 {{ result.fullScore }}）</span>
          <span v-else>当前得分（满分 {{ result.fullScore }}）</span>
          <strong>{{ graded ? result.totalScore : result.objectiveScore }}</strong>
          <ElTag size="small" :type="graded ? 'success' : 'warning'" effect="plain">{{ submissionStatusLabels[result.status] }}</ElTag>
        </div>
      </header>

      <div v-if="!graded" class="notice">
        主观题还在批阅中，现在只显示客观题自动判分的分数。教师完成批阅后刷新本页即可看到最终总分和答案解析。
      </div>

      <div class="score-grid">
        <div class="stat"><span>客观题得分</span><strong>{{ result.objectiveScore }}</strong></div>
        <div class="stat"><span>主观题得分</span><strong>{{ graded ? result.subjectiveScore : '待批阅' }}</strong></div>
        <div class="stat"><span>{{ graded ? '总分' : '客观题小计' }}</span><strong class="hl">{{ graded ? result.totalScore : result.objectiveScore }}</strong></div>
      </div>

      <section class="block">
        <div class="block-head">
          <h3>逐题对照</h3>
          <span class="block-note">共 {{ result.answers.length }} 题</span>
        </div>
        <div class="answer-list">
          <article v-for="(answer, index) in result.answers" :key="answer.questionId" class="answer-item">
            <div class="question-head">
              <span class="q-index">{{ index + 1 }}</span>
              <ElTag size="small" effect="plain">{{ answerModeLabels[answer.answerMode] }}</ElTag>
              <span class="q-score">{{ answer.fullScore }} 分</span>
              <template v-if="answer.answerMode === 'SUBJECTIVE'">
                <ElTag v-if="answer.pending" size="small" type="warning" effect="plain">待批阅</ElTag>
                <ElTag v-else size="small" type="success" effect="plain">得分 {{ answer.earnedScore }}</ElTag>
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
              <p><span>我的答案：</span><em class="my-answer">{{ answer.myAnswer || '（未作答）' }}</em></p>
              <p v-if="answer.correctAnswer !== null && answer.correctAnswer !== undefined"><span>{{ answer.answerMode === 'SUBJECTIVE' ? '参考答案：' : '正确答案：' }}</span>{{ answer.correctAnswer }}</p>
              <p v-if="answer.analysis"><span>解析：</span>{{ answer.analysis }}</p>
              <p v-if="!graded && answer.answerMode !== 'SUBJECTIVE'" class="locked">正确答案和解析在出分后显示。</p>
            </div>
          </article>
        </div>
      </section>
    </template>
  </section>
</template>

<style scoped>
.result-page { display: flex; flex-direction: column; gap: 18px; min-height: 200px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(24px, 3vw, 33px); line-height: 1.3; color: var(--navy); }
.lead { margin: 8px 0 0; color: var(--muted); font-size: 13px; }
.back { margin: 10px 0 0; font-size: 12px; }
.back a { color: #177b96; font-weight: 700; }
.score-card { display: flex; flex-direction: column; align-items: center; gap: 5px; flex-shrink: 0; min-width: 168px; padding: 16px 20px; background: #fff; border: 1px solid var(--line); border-radius: 14px; box-shadow: 0 8px 22px rgba(31,66,92,.05); }
.score-card span { font-size: 11px; color: #8a979f; }
.score-card strong { font-size: 34px; line-height: 1.05; color: #177b96; }
.score-card.pending strong { color: #b3701a; }
.notice { padding: 11px 16px; font-size: 12px; color: #8a5a12; background: #fbf3e2; border: 1px solid #f0dfb9; border-radius: 10px; }
.score-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.stat { display: flex; flex-direction: column; gap: 5px; padding: 14px 18px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 12px; }
.stat span { font-size: 11px; color: #8a979f; }
.stat strong { font-size: 21px; line-height: 1.1; color: var(--navy); }
.stat strong.hl { color: #177b96; }
.block { padding: 18px 20px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
.block-head { display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 13px; }
.block-head h3 { margin: 0; font-size: 15px; color: var(--navy); }
.block-note { font-size: 11px; color: #8a979f; }
.answer-list { display: flex; flex-direction: column; gap: 12px; }
.answer-item { padding: 14px 16px; background: #fafcfe; border: 1px solid #e4edf3; border-radius: 11px; }
.question-head { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; margin-bottom: 8px; }
.q-index { display: grid; width: 24px; height: 24px; font-size: 12px; font-weight: 800; color: #fff; place-items: center; background: #1c6d8a; border-radius: 7px; }
.q-score { font-size: 12px; font-weight: 700; color: #177b96; }
.q-stem { margin: 0 0 6px; font-size: 13px; font-weight: 600; color: var(--navy); line-height: 1.6; white-space: pre-wrap; }
.q-options { display: flex; flex-direction: column; gap: 3px; margin: 0 0 6px; padding: 0; list-style: none; font-size: 12px; color: #3d566a; }
.answer-lines { display: flex; flex-direction: column; gap: 3px; margin-top: 6px; font-size: 12px; color: #3d566a; line-height: 1.6; }
.answer-lines p { margin: 0; }
.answer-lines span { font-weight: 700; color: #2b667d; }
.my-answer { font-style: normal; color: #173b57; white-space: pre-wrap; }
.locked { color: #8a979f; font-size: 11px; }
.error-card { display: grid; padding: 50px 20px; text-align: center; place-items: center; background: rgba(255,255,255,.92); border: 1px dashed #c9dbe7; border-radius: 15px; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.error-card h3 { margin: 0; color: var(--navy); }
.error-card p { margin: 8px 0 18px; font-size: 13px; color: var(--muted); }
@media (max-width: 800px) { .page-head { flex-direction: column; } .score-grid { grid-template-columns: 1fr; } }
</style>
