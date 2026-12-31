<!--
  作用：考试结果分析页（成员 C，教师可用）。展示成绩概况、分数段分布和每道题的正确率/平均分。
-->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ElMessage, ElTag } from 'element-plus'
import { getAnalysis, type ExamAnalysis, type QuestionAnalysisItem } from '@/api/exam'
import { answerModeLabels, difficultyLabels } from '@/api/question'
import { getErrorMessage } from '@/api/http'

const route = useRoute()
const examId = computed(() => Number(route.params.id))
const analysis = ref<ExamAnalysis | null>(null)
const loading = ref(false)

const maxBucketCount = computed(() => {
  const buckets = analysis.value?.distribution ?? []
  return Math.max(1, ...buckets.map((bucket) => bucket.count))
})

function bucketWidth(count: number): string {
  if (!analysis.value || analysis.value.gradedCount <= 0 || count <= 0) return '0%'
  return `${Math.max(3, Math.round((count / maxBucketCount.value) * 100))}%`
}

function isSubjective(item: QuestionAnalysisItem): boolean {
  return item.answerMode === 'SUBJECTIVE'
}

function rateWidth(item: QuestionAnalysisItem): string {
  if (item.correctRate === null || item.correctRate === undefined) return '0%'
  return `${Math.min(100, Math.max(0, Number(item.correctRate)))}%`
}

async function load() {
  if (!Number.isFinite(examId.value)) return
  loading.value = true
  try {
    analysis.value = await getAnalysis(examId.value)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section v-loading="loading" class="analysis-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / EXAM</p>
        <h2>结果分析 · {{ analysis?.examName || '' }}</h2>
        <p v-if="analysis" class="lead">
          满分 {{ analysis.fullScore }} 分，及格线 {{ analysis.passLine }} 分（满分的 60%）。统计只包含已出分的答卷，待阅主观题会给学生造成分数偏差。
        </p>
        <p class="back">
          <RouterLink to="/modules/exam">← 返回考试列表</RouterLink>
          <RouterLink v-if="analysis" :to="{ name: 'exam-detail', params: { id: analysis.examId } }" class="ml">查看考试详情 →</RouterLink>
        </p>
      </div>
    </header>

    <template v-if="analysis">
      <div class="stat-grid">
        <div class="stat"><span>应交人数</span><strong>{{ analysis.studentCount }}</strong></div>
        <div class="stat"><span>已交卷</span><strong>{{ analysis.submittedCount }}</strong></div>
        <div class="stat"><span>已出分</span><strong>{{ analysis.gradedCount }}</strong></div>
        <div class="stat"><span>待批阅</span><strong :class="{ warn: analysis.pendingCount > 0 }">{{ analysis.pendingCount }}</strong></div>
        <div class="stat"><span>平均分</span><strong>{{ analysis.avgScore ?? '—' }}</strong></div>
        <div class="stat"><span>最高分</span><strong>{{ analysis.maxScore ?? '—' }}</strong></div>
        <div class="stat"><span>最低分</span><strong>{{ analysis.minScore ?? '—' }}</strong></div>
        <div class="stat"><span>及格率</span><strong>{{ analysis.passRate !== null ? `${analysis.passRate}%` : '—' }}</strong></div>
      </div>

      <section class="block">
        <div class="block-head">
          <h3>分数段分布</h3>
          <span class="block-note">按得分占满分的比例划分，共 {{ analysis.gradedCount }} 份已出分答卷</span>
        </div>
        <div v-if="analysis.gradedCount > 0" class="buckets">
          <div v-for="bucket in analysis.distribution" :key="bucket.label" class="bucket-row">
            <span class="bucket-label">{{ bucket.label }}</span>
            <div class="bucket-track">
              <div class="bucket-fill" :style="{ width: bucketWidth(bucket.count) }" />
            </div>
            <span class="bucket-count">{{ bucket.count }} 人</span>
          </div>
        </div>
        <p v-else class="empty-tip">还没有已出分的答卷。学生交卷且主观题批阅完成后，这里会显示分数分布。</p>
      </section>

      <section class="block">
        <div class="block-head">
          <h3>逐题分析</h3>
          <span class="block-note">客观题统计正确率，主观题统计批阅进度和平均得分</span>
        </div>
        <div class="table-card">
          <table v-if="analysis.questions.length">
            <thead>
              <tr>
                <th>#</th>
                <th>题干</th>
                <th>作答方式</th>
                <th>难度</th>
                <th>满分</th>
                <th>作答人数</th>
                <th>正确人数 / 正确率</th>
                <th>已批 / 待批</th>
                <th>平均分</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(item, index) in analysis.questions" :key="item.questionId">
                <td>{{ index + 1 }}</td>
                <td class="stem">{{ item.stem }}</td>
                <td><ElTag size="small" effect="plain">{{ answerModeLabels[item.answerMode] }}</ElTag></td>
                <td><ElTag size="small" :type="item.difficulty === 'HARD' ? 'danger' : item.difficulty === 'MEDIUM' ? 'warning' : 'success'" effect="plain">{{ difficultyLabels[item.difficulty] }}</ElTag></td>
                <td>{{ item.fullScore }}</td>
                <td>{{ item.submittedCount }}</td>
                <td>
                  <template v-if="!isSubjective(item)">
                    <div class="rate-cell">
                      <span class="rate-text">{{ item.correctCount ?? 0 }} 人 · {{ item.correctRate !== null ? `${item.correctRate}%` : '—' }}</span>
                      <div class="rate-track"><div class="rate-fill" :style="{ width: rateWidth(item) }" /></div>
                    </div>
                  </template>
                  <span v-else class="muted">—</span>
                </td>
                <td>
                  <template v-if="isSubjective(item)">
                    <span class="count-pill">{{ item.gradedCount ?? 0 }} 已批</span>
                    <span v-if="(item.pendingCount ?? 0) > 0" class="count-pill pending">{{ item.pendingCount }} 待批</span>
                  </template>
                  <span v-else class="muted">自动判分</span>
                </td>
                <td>{{ item.avgScore ?? '—' }}</td>
              </tr>
            </tbody>
          </table>
          <p v-else class="empty-tip">这场考试没有题目。</p>
        </div>
      </section>
    </template>
  </section>
</template>

<style scoped>
.analysis-page { display: flex; flex-direction: column; gap: 20px; min-height: 200px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 760px; margin: 8px 0 0; color: var(--muted); }
.back { margin: 10px 0 0; font-size: 12px; }
.back a { color: #177b96; font-weight: 700; }
.back a.ml { margin-left: 14px; }
.stat-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.stat { display: flex; flex-direction: column; gap: 5px; padding: 14px 18px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 12px; }
.stat span { font-size: 11px; color: #8a979f; }
.stat strong { font-size: 22px; line-height: 1.1; color: var(--navy); }
.stat strong.warn { color: #b3701a; }
.block { padding: 18px 20px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
.block-head { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; margin-bottom: 14px; }
.block-head h3 { margin: 0; font-size: 15px; color: var(--navy); }
.block-note { font-size: 11px; color: #8a979f; }
.buckets { display: flex; flex-direction: column; gap: 10px; }
.bucket-row { display: grid; grid-template-columns: 76px 1fr 54px; gap: 12px; align-items: center; }
.bucket-label { font-size: 12px; font-weight: 700; color: #3b5264; }
.bucket-track { height: 14px; overflow: hidden; background: #eef4f8; border-radius: 999px; }
.bucket-fill { height: 100%; background: linear-gradient(90deg, #2c8aa6, #1c6d8a); border-radius: 999px; transition: width .3s ease; }
.bucket-count { font-size: 12px; color: #3d566a; text-align: right; }
.empty-tip { margin: 4px 0 0; font-size: 12px; color: #8a979f; }
.table-card { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 11px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
td { padding: 11px 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; vertical-align: middle; }
tbody tr:last-child td { border-bottom: 0; }
td.stem { max-width: 320px; color: var(--navy); font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rate-cell { min-width: 110px; }
.rate-text { display: block; margin-bottom: 4px; font-size: 11px; color: #3d566a; }
.rate-track { height: 6px; overflow: hidden; background: #eef4f8; border-radius: 999px; }
.rate-fill { height: 100%; background: #2c8aa6; border-radius: 999px; }
.muted { font-size: 12px; color: #8a979f; }
.count-pill { padding: 2px 8px; font-size: 11px; font-weight: 700; color: #1a7188; background: #e8f5f8; border-radius: 999px; }
.count-pill.pending { margin-left: 4px; color: #8a5a12; background: #fbf0dd; }
@media (max-width: 800px) { .stat-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
</style>
