<!--
  作用：题目批量操作页（成员 C，教师可用）。勾选题目后批量修改难度、移动到同作答方式的其他题库，或批量删除。
-->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ElButton, ElMessage, ElMessageBox, ElOption, ElSelect, ElTag } from 'element-plus'
import {
  answerModeLabels,
  batchDeleteQuestions,
  batchDifficultyQuestions,
  batchMoveQuestions,
  difficultyLabels,
  listBankOptions,
  listQuestions,
  type Difficulty,
  type QuestionBankItem,
  type QuestionItem,
} from '@/api/question'
import { getErrorMessage } from '@/api/http'

const route = useRoute()
const bankId = computed(() => Number(route.query.bankId))
const bank = ref<QuestionBankItem | null>(null)
const banks = ref<QuestionBankItem[]>([])
const questions = ref<QuestionItem[]>([])
const selected = ref<number[]>([])
const loading = ref(false)
const working = ref(false)
const targetDifficulty = ref<Difficulty | ''>('')
const targetBankId = ref<number | null>(null)

const difficultyOptions: Difficulty[] = ['EASY', 'MEDIUM', 'HARD']
const targetBanks = computed(() =>
  banks.value.filter((item) => item.id !== bankId.value && item.answerMode === bank.value?.answerMode),
)
const allChecked = computed(() => questions.value.length > 0 && selected.value.length === questions.value.length)

function toggle(id: number) {
  if (selected.value.includes(id)) {
    selected.value = selected.value.filter((item) => item !== id)
  } else {
    selected.value = [...selected.value, id]
  }
}

function toggleAll() {
  selected.value = allChecked.value ? [] : questions.value.map((item) => item.id)
}

async function loadAll() {
  if (!Number.isFinite(bankId.value)) return
  loading.value = true
  try {
    const collected: QuestionItem[] = []
    let page = 1
    while (page <= 20) {
      const result = await listQuestions({ bankId: bankId.value, page, size: 100 })
      collected.push(...result.items)
      if (collected.length >= result.total || result.items.length === 0) break
      page += 1
    }
    questions.value = collected
    selected.value = selected.value.filter((id) => collected.some((item) => item.id === id))
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

async function loadBanks() {
  try {
    banks.value = await listBankOptions()
    bank.value = banks.value.find((item) => item.id === bankId.value) ?? null
  } catch {
    // 题库信息加载失败时仍展示题目列表。
  }
}

async function applyDifficulty() {
  if (!selected.value.length) {
    ElMessage.warning('请先勾选题目')
    return
  }
  if (!targetDifficulty.value) {
    ElMessage.warning('请选择目标难度')
    return
  }
  working.value = true
  try {
    const result = await batchDifficultyQuestions(selected.value, targetDifficulty.value)
    ElMessage.success(`已将 ${result.affected} 道题改为${difficultyLabels[targetDifficulty.value]}`)
    await loadAll()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    working.value = false
  }
}

async function applyMove() {
  if (!selected.value.length) {
    ElMessage.warning('请先勾选题目')
    return
  }
  if (!targetBankId.value) {
    ElMessage.warning('请选择目标题库')
    return
  }
  const target = banks.value.find((item) => item.id === targetBankId.value)
  try {
    await ElMessageBox.confirm(`确定把选中的 ${selected.value.length} 道题移动到“${target?.name ?? ''}”吗？`, '批量移动题目', {
      type: 'warning',
      confirmButtonText: '确认移动',
      cancelButtonText: '取消',
    })
    working.value = true
    const result = await batchMoveQuestions(selected.value, targetBankId.value)
    ElMessage.success(`已移动 ${result.affected} 道题`)
    await loadAll()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  } finally {
    working.value = false
  }
}

async function applyDelete() {
  if (!selected.value.length) {
    ElMessage.warning('请先勾选题目')
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selected.value.length} 道题吗？删除后不能恢复。`, '批量删除题目', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    working.value = true
    const result = await batchDeleteQuestions(selected.value)
    ElMessage.success(`已删除 ${result.affected} 道题`)
    await loadAll()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  } finally {
    working.value = false
  }
}

onMounted(async () => {
  if (!Number.isFinite(bankId.value)) return
  await Promise.all([loadBanks(), loadAll()])
})
</script>

<template>
  <section class="batch-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / QUESTION BANK</p>
        <h2>批量操作题目</h2>
        <p class="lead">
          <template v-if="bank">
            题库：{{ bank.courseName }} · {{ bank.typeName }} · {{ bank.name }}
            <ElTag size="small" effect="plain" style="margin-left: 8px">{{ answerModeLabels[bank.answerMode] }}</ElTag>
          </template>
          勾选题目后可批量改难度、移动到同作答方式的其他题库，或批量删除。
        </p>
        <p class="back"><RouterLink :to="{ name: 'question-list', params: { bankId } }">← 返回题目列表</RouterLink></p>
      </div>
    </header>

    <div class="toolbar">
      <div class="toolbar-item">
        <ElSelect v-model="targetDifficulty" placeholder="目标难度" style="width: 130px">
          <ElOption v-for="level in difficultyOptions" :key="level" :label="difficultyLabels[level]" :value="level" />
        </ElSelect>
        <ElButton :loading="working" @click="applyDifficulty">批量改难度</ElButton>
      </div>
      <div class="toolbar-item">
        <ElSelect v-model="targetBankId" placeholder="目标题库（同作答方式）" style="width: 260px" :disabled="!targetBanks.length">
          <ElOption v-for="item in targetBanks" :key="item.id" :label="`${item.courseName} · ${item.typeName} · ${item.name}`" :value="item.id" />
        </ElSelect>
        <ElButton :loading="working" :disabled="!targetBanks.length" @click="applyMove">批量移动</ElButton>
        <small v-if="!targetBanks.length" class="hint">当前课程下没有其他同作答方式的题库</small>
      </div>
      <div class="toolbar-item right">
        <span class="selected-count">已选 <strong>{{ selected.length }}</strong> / {{ questions.length }} 道</span>
        <ElButton type="danger" plain :loading="working" @click="applyDelete">批量删除</ElButton>
      </div>
    </div>

    <div v-loading="loading" class="table-card">
      <table v-if="questions.length">
        <thead>
          <tr>
            <th class="check-col">
              <input type="checkbox" :checked="allChecked" aria-label="全选" @change="toggleAll" />
            </th>
            <th>题干</th>
            <th>难度</th>
            <th>答案</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in questions" :key="item.id" :class="{ picked: selected.includes(item.id) }">
            <td class="check-col">
              <input type="checkbox" :checked="selected.includes(item.id)" :aria-label="`选择题目 ${item.id}`" @change="toggle(item.id)" />
            </td>
            <td class="stem">
              <strong>{{ item.stem }}</strong>
              <small v-if="item.options.length">{{ item.options.map((option) => `${option.key}. ${option.content}`).join('；') }}</small>
            </td>
            <td><ElTag size="small" :type="item.difficulty === 'HARD' ? 'danger' : item.difficulty === 'MEDIUM' ? 'warning' : 'success'" effect="plain">{{ difficultyLabels[item.difficulty] }}</ElTag></td>
            <td class="answer">{{ item.answer }}</td>
          </tr>
        </tbody>
      </table>
      <div v-else-if="!loading" class="empty">
        <div class="empty-mark">批</div>
        <h3>这个题库还没有题目</h3>
        <p>先到题目列表新建题目，再回来做批量操作。</p>
        <ElButton type="primary" @click="$router.push({ name: 'question-create', query: { bankId: String(bankId) } })">新建题目</ElButton>
      </div>
    </div>
  </section>
</template>

<style scoped>
.batch-page { display: flex; flex-direction: column; gap: 20px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 760px; margin: 8px 0 0; color: var(--muted); }
.back { margin: 10px 0 0; font-size: 12px; }
.back a { color: #177b96; font-weight: 700; }
.toolbar { display: flex; flex-wrap: wrap; gap: 14px 22px; align-items: center; padding: 14px 16px; background: #fff; border: 1px solid var(--line); border-radius: 12px; }
.toolbar-item { display: flex; gap: 8px; align-items: center; }
.toolbar-item.right { margin-left: auto; }
.hint { font-size: 11px; color: #8a979f; }
.selected-count { font-size: 12px; color: var(--muted); }
.selected-count strong { color: #177b96; font-size: 15px; }
.table-card { min-height: 160px; padding: 6px 18px; overflow-x: auto; background: rgba(255,255,255,.92); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 11px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
td { padding: 13px 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; vertical-align: middle; }
tbody tr:last-child td { border-bottom: 0; }
tbody tr.picked td { background: #f0f8fb; }
.check-col { width: 36px; text-align: center; }
.check-col input { width: 15px; height: 15px; cursor: pointer; accent-color: #1a7188; }
td.stem { max-width: 460px; }
td.stem strong { display: block; color: var(--navy); font-weight: 600; line-height: 1.5; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
td.stem small { display: block; margin-top: 4px; font-size: 11px; color: #8a979f; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 440px; }
td.answer { max-width: 160px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 600; color: #1a7188; }
.empty { display: grid; padding: 46px 20px; text-align: center; place-items: center; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.empty h3 { margin: 0; color: var(--navy); }
.empty p { margin: 6px 0 16px; font-size: 13px; color: var(--muted); }
@media (max-width: 800px) { .toolbar-item.right { margin-left: 0; } }
</style>
