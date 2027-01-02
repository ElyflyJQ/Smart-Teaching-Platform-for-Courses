<!--
  作用：题目新建/编辑页（成员 C，教师可用）。根据题库所属题型的作答方式，切换选项编辑器和答案输入方式。
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ElButton, ElCheckbox, ElCheckboxGroup, ElInput, ElMessage, ElOption, ElRadio, ElRadioGroup, ElSelect, ElTag } from 'element-plus'
import {
  answerModeLabels,
  createQuestion,
  difficultyLabels,
  getQuestion,
  listBankOptions,
  updateQuestion,
  type AnswerMode,
  type Difficulty,
  type QuestionBankItem,
  type QuestionOption,
} from '@/api/question'
import { getErrorMessage } from '@/api/http'

const route = useRoute()
const router = useRouter()
const editingId = computed(() => (route.params.id ? Number(route.params.id) : null))
const isChoice = computed(() => answerMode.value === 'SINGLE_CHOICE' || answerMode.value === 'MULTIPLE_CHOICE')

const banks = ref<QuestionBankItem[]>([])
const bankId = ref<number | null>(null)
const answerMode = ref<AnswerMode | null>(null)
const courseId = ref<number>()
import KnowledgeSelector, { type Chapter } from '@/components/knowledge/KnowledgeSelector.vue'
import { api as knowledgeApi } from '@/api/http'
import { watch as watchCourse } from 'vue'
import { ElMessage as knowledgeMessage } from 'element-plus'
const knowledgeIds = ref<number[]>([])
const chapters = ref<Chapter[]>([])
watchCourse(courseId, async id => {
  chapters.value = []
  if (!id) return
  try {
    const result = await knowledgeApi.get<Chapter[]>('/knowledge',{courseId:id})
    if (id===courseId.value) chapters.value = result
  } catch { knowledgeMessage.error('加载课程知识点失败，请刷新') }
})
const editBankText = ref('')
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  stem: '',
  analysis: '',
  difficulty: 'EASY' as Difficulty,
  textAnswer: '',
})
const options = ref<QuestionOption[]>([])
const singleAnswer = ref('')
const multipleAnswer = ref<string[]>([])
const trueFalseAnswer = ref('')

const difficultyOptions: Difficulty[] = ['EASY', 'MEDIUM', 'HARD']
const modeHints: Record<AnswerMode, string> = {
  SINGLE_CHOICE: '设置选项后，在选项里点选唯一正确答案。',
  MULTIPLE_CHOICE: '设置选项后，勾选所有正确答案，考试时全对才得分。',
  TRUE_FALSE: '选择“正确”或“错误”作为标准答案。',
  FILL_BLANK: '填写标准答案文本，判分时忽略首尾空格和大小写。',
  SUBJECTIVE: '主观题没有固定标准答案，由教师批阅时给分，可填写参考答案。',
}

function nextKey(index: number): string {
  return String.fromCharCode(65 + index)
}

function rekeyOptions() {
  options.value.forEach((option, index) => {
    option.key = nextKey(index)
  })
}

function ensureOptions() {
  if (isChoice.value && options.value.length === 0) {
    options.value = [
      { key: 'A', content: '' },
      { key: 'B', content: '' },
      { key: 'C', content: '' },
      { key: 'D', content: '' },
    ]
  }
}

function addOption() {
  if (options.value.length >= 8) {
    ElMessage.warning('最多设置 8 个选项')
    return
  }
  options.value.push({ key: nextKey(options.value.length), content: '' })
}

function removeOption(index: number) {
  if (options.value.length <= 2) {
    ElMessage.warning('至少保留 2 个选项')
    return
  }
  const removedKey = options.value[index].key
  options.value.splice(index, 1)
  rekeyOptions()
  if (singleAnswer.value === removedKey) singleAnswer.value = ''
  multipleAnswer.value = multipleAnswer.value.filter((key) => key !== removedKey)
}

function normalizeTrueFalse(value: string): string {
  const text = value.trim().toUpperCase()
  if (['T', 'TRUE', '正确', '对', '√'].includes(value.trim()) || text === 'T' || text === 'TRUE') return 'T'
  if (['F', 'FALSE', '错误', '错', '×'].includes(value.trim()) || text === 'F' || text === 'FALSE') return 'F'
  if (value.includes('正确')) return 'T'
  if (value.includes('错误')) return 'F'
  return ''
}

function onBankChange(id: number) {
  const selected = banks.value.find((item) => item.id === id)
  courseId.value = selected?.courseId
  knowledgeIds.value = []
  answerMode.value = selected?.answerMode ?? null
  singleAnswer.value = ''
  multipleAnswer.value = []
  trueFalseAnswer.value = ''
  options.value = []
  ensureOptions()
}

async function loadBanks() {
  try {
    banks.value = await listBankOptions()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  }
}

async function loadQuestion(id: number) {
  loading.value = true
  try {
    const question = await getQuestion(id)
    bankId.value = question.bankId
    courseId.value = question.courseId
    knowledgeIds.value = question.knowledgeIds
    answerMode.value = question.answerMode
    editBankText.value = `${question.courseName} · ${question.typeName} · ${question.bankName}`
    form.stem = question.stem
    form.analysis = question.analysis ?? ''
    form.difficulty = question.difficulty
    if (question.answerMode === 'SINGLE_CHOICE') {
      options.value = question.options.map((option) => ({ key: option.key.toUpperCase(), content: option.content }))
      singleAnswer.value = question.answer.trim().toUpperCase()
    } else if (question.answerMode === 'MULTIPLE_CHOICE') {
      options.value = question.options.map((option) => ({ key: option.key.toUpperCase(), content: option.content }))
      multipleAnswer.value = question.answer
        .split(/[,，、\s]+/)
        .map((part) => part.trim().toUpperCase())
        .filter(Boolean)
    } else if (question.answerMode === 'TRUE_FALSE') {
      trueFalseAnswer.value = normalizeTrueFalse(question.answer)
    } else {
      form.textAnswer = question.answer
    }
    ensureOptions()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function buildAnswer(): string | null {
  if (answerMode.value === 'SINGLE_CHOICE') return singleAnswer.value || null
  if (answerMode.value === 'MULTIPLE_CHOICE') {
    return multipleAnswer.value.length ? [...multipleAnswer.value].sort().join(',') : null
  }
  if (answerMode.value === 'TRUE_FALSE') return trueFalseAnswer.value || null
  return form.textAnswer.trim() || null
}

async function submitForm() {
  if (!bankId.value) {
    ElMessage.warning('请先选择题库')
    return
  }
  if (!answerMode.value) {
    ElMessage.warning('题库所属题型没有作答方式')
    return
  }
  const stem = form.stem.trim()
  if (!stem) {
    ElMessage.warning('请输入题干')
    return
  }
  let optionPayload: QuestionOption[] = []
  if (isChoice.value) {
    if (options.value.length < 2) {
      ElMessage.warning('选择题至少需要 2 个选项')
      return
    }
    if (options.value.some((option) => !option.content.trim())) {
      ElMessage.warning('请填写完整的选项内容')
      return
    }
    rekeyOptions()
    optionPayload = options.value.map((option) => ({ key: option.key, content: option.content.trim() }))
  }
  const answer = buildAnswer()
  if (!answer) {
    ElMessage.warning('请设置标准答案')
    return
  }
  saving.value = true
  try {
    const payload = {
      bankId: bankId.value, knowledgeIds: knowledgeIds.value,
      stem,
      options: optionPayload,
      answer,
      analysis: form.analysis.trim() || null,
      difficulty: form.difficulty,
    }
    if (editingId.value) {
      await updateQuestion(editingId.value, payload)
      ElMessage.success('题目已更新')
    } else {
      await createQuestion(payload)
      ElMessage.success('题目创建成功')
    }
    await router.push({ name: 'question-list', params: { bankId: bankId.value } })
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadBanks()
  if (editingId.value) {
    await loadQuestion(editingId.value)
  } else {
    const fromQuery = Number(route.query.bankId)
    if (Number.isFinite(fromQuery) && fromQuery > 0) {
      bankId.value = fromQuery
      onBankChange(fromQuery)
    }
  }
})
</script>

<template>
  <section class="form-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / QUESTION BANK</p>
        <h2>{{ editingId ? '编辑题目' : '新建题目' }}</h2>
        <p class="lead">作答方式由题库所属题型决定，不能单独修改。选项编号会自动按 A、B、C… 排列。</p>
        <p class="back">
          <RouterLink v-if="bankId" :to="{ name: 'question-list', params: { bankId } }">← 返回题目列表</RouterLink>
          <RouterLink v-else to="/modules/question">← 返回题型列表</RouterLink>
        </p>
      </div>
    </header>

    <div v-loading="loading" class="form-card">
      <form class="form" @submit.prevent="submitForm">
        <label class="field">
          <span>所属题库 <i>*</i></span>
          <div v-if="editingId" class="bank-static">
            {{ editBankText }}
            <ElTag v-if="answerMode" size="small" effect="plain" style="margin-left: 8px">{{ answerModeLabels[answerMode] }}</ElTag>
          </div>
          <template v-else>
            <ElSelect v-model="bankId" placeholder="请选择题库（题库的题型决定作答方式）" style="width: 100%" @change="onBankChange">
              <ElOption
                v-for="bank in banks"
                :key="bank.id"
                :label="`${bank.courseName} · ${bank.typeName} · ${bank.name}（${answerModeLabels[bank.answerMode]}）`"
                :value="bank.id"
              />
            </ElSelect>
            <small v-if="!banks.length">还没有题库，请先回到题型列表，在题型下新建题库。</small>
            <small v-else-if="answerMode">{{ modeHints[answerMode] }}</small>
          </template>
        </label>

        <label class="field">
          <span>关联知识点</span>
          <KnowledgeSelector v-if="courseId" v-model="knowledgeIds" :chapters="chapters" />
          <small v-else>请选择已绑定课程的题库</small>
        </label>
        <label class="field">
          <span>题干 <i>*</i></span>
          <ElInput v-model="form.stem" type="textarea" :rows="3" maxlength="1000" show-word-limit placeholder="输入题目内容" />
        </label>

        <div v-if="isChoice" class="field">
          <span>选项 <i>*</i></span>
          <div v-for="(option, index) in options" :key="index" class="option-row">
            <span class="option-key">{{ option.key }}</span>
            <ElInput v-model="option.content" maxlength="300" :placeholder="`选项 ${option.key} 的内容`" />
            <button type="button" class="remove-option" title="删除该选项" @click="removeOption(index)">删除</button>
          </div>
          <ElButton v-if="options.length < 8" size="small" @click="addOption">＋ 添加选项</ElButton>
        </div>

        <div class="field">
          <span>标准答案 <i>*</i></span>
          <template v-if="answerMode === 'SINGLE_CHOICE'">
            <ElRadioGroup v-model="singleAnswer">
              <ElRadio v-for="option in options" :key="option.key" :value="option.key">{{ option.key }}. {{ option.content || '（未填写）' }}</ElRadio>
            </ElRadioGroup>
          </template>
          <template v-else-if="answerMode === 'MULTIPLE_CHOICE'">
            <ElCheckboxGroup v-model="multipleAnswer">
              <ElCheckbox v-for="option in options" :key="option.key" :value="option.key">{{ option.key }}. {{ option.content || '（未填写）' }}</ElCheckbox>
            </ElCheckboxGroup>
          </template>
          <template v-else-if="answerMode === 'TRUE_FALSE'">
            <ElRadioGroup v-model="trueFalseAnswer">
              <ElRadio value="T">正确</ElRadio>
              <ElRadio value="F">错误</ElRadio>
            </ElRadioGroup>
          </template>
          <template v-else-if="answerMode === 'FILL_BLANK'">
            <ElInput v-model="form.textAnswer" maxlength="300" placeholder="填写标准答案，例如 notify()" />
          </template>
          <template v-else-if="answerMode === 'SUBJECTIVE'">
            <ElInput v-model="form.textAnswer" type="textarea" :rows="3" maxlength="1000" placeholder="填写参考答案（主观题由教师批阅，不会自动判分）" />
          </template>
          <small v-else>请先选择题库，题库所属题型决定作答方式。</small>
        </div>

        <label class="field">
          <span>解析</span>
          <ElInput v-model="form.analysis" type="textarea" :rows="3" maxlength="1000" show-word-limit placeholder="可选，说明解题思路，考试出分后向学生展示" />
        </label>

        <label class="field">
          <span>难度 <i>*</i></span>
          <ElSelect v-model="form.difficulty" style="width: 220px">
            <ElOption v-for="level in difficultyOptions" :key="level" :label="difficultyLabels[level]" :value="level" />
          </ElSelect>
        </label>

        <div class="form-actions">
          <ElButton @click="bankId ? router.push({ name: 'question-list', params: { bankId } }) : router.push('/modules/question')">取消</ElButton>
          <ElButton type="primary" :loading="saving" @click="submitForm">{{ editingId ? '保存修改' : '创建题目' }}</ElButton>
        </div>
      </form>
    </div>
  </section>
</template>

<style scoped>
.form-page { display: flex; flex-direction: column; gap: 20px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 720px; margin: 8px 0 0; color: var(--muted); }
.back { margin: 10px 0 0; font-size: 12px; }
.back a { color: #177b96; font-weight: 700; }
.form-card { max-width: 820px; padding: 26px 28px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
.bank-static { padding: 10px 12px; font-size: 13px; color: #2c4a60; background: #f3f8fb; border: 1px solid #e0eaf1; border-radius: 8px; }
.field { display: block; margin-bottom: 18px; }
.field > span { display: block; margin-bottom: 7px; font-size: 12px; font-weight: 700; color: #3b5264; }
.field i { font-style: normal; color: #c25c4a; }
.field small { display: block; margin-top: 6px; font-size: 11px; color: #8a979f; }
.option-row { display: flex; gap: 8px; align-items: center; margin-bottom: 8px; }
.option-key { display: grid; flex-shrink: 0; width: 28px; height: 28px; font-size: 12px; font-weight: 800; color: #1a7188; place-items: center; background: #e8f5f8; border-radius: 8px; }
.remove-option { flex-shrink: 0; padding: 3px 8px; font-size: 12px; color: #b45345; cursor: pointer; background: transparent; border: 0; border-radius: 6px; }
.remove-option:hover { background: #fbeae7; }
.form-actions { display: flex; gap: 10px; justify-content: flex-end; padding-top: 6px; }
@media (max-width: 800px) { .form-card { padding: 18px 16px; } }
</style>
