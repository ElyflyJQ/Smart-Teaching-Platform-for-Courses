<!--
  作用：题库下的题目列表页（成员 C，教师可用）。按难度、关键词筛选题目，分页展示，支持新建、编辑、删除和进入批量操作。
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ElButton, ElInput, ElMessage, ElMessageBox, ElOption, ElPagination, ElSelect, ElTag } from 'element-plus'
import {
  answerModeLabels,
  deleteQuestion,
  difficultyLabels,
  listBankOptions,
  listQuestions,
  type Difficulty,
  type QuestionBankItem,
  type QuestionItem,
} from '@/api/question'
import KnowledgeTags from '@/components/knowledge/KnowledgeTags.vue'
import type { Chapter } from '@/components/knowledge/KnowledgeSelector.vue'
import { api, getErrorMessage } from '@/api/http'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const bankId = computed(() => Number(route.params.bankId))
const bank = ref<QuestionBankItem | null>(null)
const chapters = ref<Chapter[]>([])
const questions = ref<QuestionItem[]>([])
const total = ref(0)
const loading = ref(false)
const filters = reactive<{ difficulty: Difficulty | ''; keyword: string }>({ difficulty: '', keyword: '' })
const page = ref(1)
const size = ref(10)

const difficultyOptions: Difficulty[] = ['EASY', 'MEDIUM', 'HARD']

function optionText(item: QuestionItem): string {
  return item.options.map((option) => `${option.key}. ${option.content}`).join('；')
}

async function loadBank() {
  try {
    chapters.value=[]
    const banks = await listBankOptions()
    bank.value = banks.find((item) => item.id === bankId.value) ?? null
    const id=bank.value?.courseId
    if(id) chapters.value = await api.get<Chapter[]>("/knowledge",{courseId:id})
  } catch {
    // 题库信息加载失败时仍展示题目列表。
  }
}

async function loadQuestions() {
  if (!Number.isFinite(bankId.value)) return
  loading.value = true
  try {
    const result = await listQuestions({
      bankId: bankId.value,
      difficulty: filters.difficulty || undefined,
      keyword: filters.keyword || undefined,
      page: page.value,
      size: size.value,
    })
    questions.value = result.items
    total.value = result.total
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  loadQuestions()
}

function resetFilters() {
  filters.difficulty = ''
  filters.keyword = ''
  search()
}

function handleSizeChange() {
  page.value = 1
  loadQuestions()
}

function handlePageChange() {
  loadQuestions()
}

async function removeQuestion(item: QuestionItem) {
  try {
    await ElMessageBox.confirm(`确定删除这道题吗？删除后不能恢复。\n${item.stem.slice(0, 40)}${item.stem.length > 40 ? '…' : ''}`, '删除题目', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await deleteQuestion(item.id)
    ElMessage.success('题目已删除')
    if (questions.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await loadQuestions()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  }
}

async function refresh() {
  page.value = 1
  await Promise.all([loadBank(), loadQuestions()])
}

onMounted(refresh)
watch(bankId, refresh)
</script>

<template>
  <section class="question-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / QUESTION BANK</p>
        <h2>{{ bank?.name || '题目列表' }}</h2>
        <p class="lead">
          <template v-if="bank">
            {{ bank.courseName }} · {{ bank.typeName }}
            <ElTag size="small" effect="plain" style="margin-left: 8px">{{ answerModeLabels[bank.answerMode] }}</ElTag>
            <span v-if="bank.description"> · {{ bank.description }}</span>
          </template>
          <template v-else>共 {{ total }} 道题</template>
        </p>
        <p class="back">
          <RouterLink v-if="bank" :to="{ name: 'question-banks', params: { typeId: bank.typeId } }">← 返回题库列表</RouterLink>
          <RouterLink v-else to="/modules/question">← 返回题型列表</RouterLink>
        </p>
      </div>
      <div class="head-actions">
        <ElButton :disabled="!total" @click="$router.push({ name: 'question-batch', query: { bankId: String(bankId) } })">批量操作</ElButton>
        <ElButton type="primary" size="large" @click="$router.push({ name: 'question-create', query: { bankId: String(bankId) } })">＋ 新建题目</ElButton>
      </div>
    </header>

    <form class="filters" @submit.prevent="search">
      <ElSelect v-model="filters.difficulty" placeholder="按难度筛选" clearable style="width: 100%">
        <ElOption v-for="level in difficultyOptions" :key="level" :label="difficultyLabels[level]" :value="level" />
      </ElSelect>
      <ElInput v-model="filters.keyword" placeholder="搜索题干或解析" clearable />
      <ElButton type="primary" native-type="submit" :loading="loading">查询</ElButton>
      <ElButton @click="resetFilters">重置</ElButton>
    </form>

    <div v-loading="loading" class="table-card">
      <table v-if="questions.length">
        <thead>
          <tr>
            <th>题干</th>
            <th>难度</th>
            <th>答案</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in questions" :key="item.id">
            <td class="stem">
              <strong>{{ item.stem }}</strong>
              <KnowledgeTags :ids="item.knowledgeIds" :chapters="chapters" />
              <small v-if="item.options.length">{{ optionText(item) }}</small>
            </td>
            <td><ElTag size="small" :type="item.difficulty === 'HARD' ? 'danger' : item.difficulty === 'MEDIUM' ? 'warning' : 'success'" effect="plain">{{ difficultyLabels[item.difficulty] }}</ElTag></td>
            <td class="answer">{{ item.answer }}</td>
            <td>{{ formatDateTime(item.updatedAt) }}</td>
            <td class="actions">
              <button type="button" class="link-button" @click="$router.push({ name: 'question-edit', params: { id: item.id }, query: { bankId: String(item.bankId) } })">编辑</button>
              <button type="button" class="link-button danger" @click="removeQuestion(item)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else-if="!loading" class="empty">
        <div class="empty-mark">题</div>
        <h3>{{ filters.difficulty || filters.keyword ? '没有符合条件的题目' : '这个题库还没有题目' }}</h3>
        <p>点右上角“新建题目”录入第一道题，可以一次录多道不同难度的题目。</p>
        <ElButton type="primary" @click="$router.push({ name: 'question-create', query: { bankId: String(bankId) } })">新建题目</ElButton>
      </div>
      <div v-if="total > 0" class="pager">
        <ElPagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </section>
</template>

<style scoped>
.question-page { display: flex; flex-direction: column; gap: 20px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.head-actions { display: flex; gap: 10px; flex-shrink: 0; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 720px; margin: 8px 0 0; color: var(--muted); }
.back { margin: 10px 0 0; font-size: 12px; }
.back a { color: #177b96; font-weight: 700; }
.filters { display: grid; grid-template-columns: 1fr 1.2fr auto auto; gap: 10px; padding: 16px; background: #fff; border: 1px solid var(--line); border-radius: 12px; }
.table-card { min-height: 160px; padding: 6px 18px; overflow-x: auto; background: rgba(255,255,255,.92); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 11px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
td { padding: 13px 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; vertical-align: middle; }
tbody tr:last-child td { border-bottom: 0; }
td.stem { max-width: 420px; }
td.stem strong { display: block; color: var(--navy); font-weight: 600; line-height: 1.5; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
td.stem small { display: block; margin-top: 4px; font-size: 11px; color: #8a979f; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 400px; }
td.answer { max-width: 160px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 600; color: #1a7188; }
.actions { white-space: nowrap; }
.link-button { padding: 3px 6px; font-size: 12px; color: #365d77; cursor: pointer; background: transparent; border: 0; border-radius: 6px; }
.link-button:hover { background: #e6f0f7; }
.link-button.danger { color: #b45345; }
.link-button.danger:hover { background: #fbeae7; }
.pager { display: flex; justify-content: flex-end; padding: 12px 0; border-top: 1px solid #eaf0f4; }
.empty { display: grid; padding: 46px 20px; text-align: center; place-items: center; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.empty h3 { margin: 0; color: var(--navy); }
.empty p { margin: 6px 0 16px; font-size: 13px; color: var(--muted); }
@media (max-width: 800px) { .page-head { flex-direction: column; } .filters { grid-template-columns: 1fr 1fr; } }
</style>
