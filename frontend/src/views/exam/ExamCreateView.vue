<!--
  作用：考试创建/编辑页（成员 C，教师可用）。设置考试基本信息、关联班级，并从自己的题库里挑题组卷、设置每题分值。
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  ElButton,
  ElDatePicker,
  ElInput,
  ElInputNumber,
  ElMessage,
  ElOption,
  ElSelect,
  ElTag,
} from 'element-plus'
import {
  answerModeLabels,
  difficultyLabels,
  listBankOptions,
  listCourses,
  listQuestions,
  type AnswerMode,
  type QuestionBankItem,
  type QuestionItem,
} from '@/api/question'
import { createExam, getExam, updateExam } from '@/api/exam'
import { listClasses, type ClassListItem } from '@/api/schoolclass'
import { getErrorMessage } from '@/api/http'

interface PickedQuestion {
  questionId: number
  stem: string
  answerMode: AnswerMode
  bankName: string
  score: number
}

const route = useRoute()
const router = useRouter()
const editingId = computed(() => (route.params.id ? Number(route.params.id) : null))

const classes = ref<ClassListItem[]>([])
const courses = ref<string[]>([])
const banks = ref<QuestionBankItem[]>([])
const pickBankId = ref<number | null>(null)
const pickQuestions = ref<QuestionItem[]>([])
const pickLoading = ref(false)
const selected = ref<PickedQuestion[]>([])
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  name: '',
  courseName: '',
  durationMinutes: 90,
  startTime: '',
  endTime: '',
  classIds: [] as number[],
})

const selectedIds = computed(() => new Set(selected.value.map((item) => item.questionId)))
const totalScore = computed(() => selected.value.reduce((sum, item) => sum + (Number(item.score) || 0), 0))
const totalStudents = computed(() =>
  classes.value.filter((item) => form.classIds.includes(item.id)).reduce((sum, item) => sum + item.studentCount, 0),
)

async function loadBanks() {
  try {
    banks.value = await listBankOptions(form.courseName || undefined)
    if (pickBankId.value && !banks.value.some((bank) => bank.id === pickBankId.value)) {
      pickBankId.value = null
      pickQuestions.value = []
    }
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  }
}

async function loadPickQuestions() {
  if (!pickBankId.value) {
    pickQuestions.value = []
    return
  }
  pickLoading.value = true
  try {
    const collected: QuestionItem[] = []
    let page = 1
    while (page <= 10) {
      const result = await listQuestions({ bankId: pickBankId.value, page, size: 100 })
      collected.push(...result.items)
      if (collected.length >= result.total || result.items.length === 0) break
      page += 1
    }
    pickQuestions.value = collected
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    pickLoading.value = false
  }
}

function togglePick(question: QuestionItem) {
  if (selectedIds.value.has(question.id)) {
    selected.value = selected.value.filter((item) => item.questionId !== question.id)
  } else {
    selected.value = [
      ...selected.value,
      {
        questionId: question.id,
        stem: question.stem,
        answerMode: question.answerMode,
        bankName: question.bankName,
        score: 5,
      },
    ]
  }
}

function removePicked(questionId: number) {
  selected.value = selected.value.filter((item) => item.questionId !== questionId)
}

watch(
  () => form.courseName,
  () => {
    if (!loading.value) {
      loadBanks()
    }
  },
)

async function loadExam(id: number) {
  loading.value = true
  try {
    const detail = await getExam(id)
    form.name = detail.name
    form.courseName = detail.courseName
    form.durationMinutes = detail.durationMinutes
    form.startTime = detail.startTime
    form.endTime = detail.endTime
    form.classIds = detail.classes.map((item) => item.id)
    selected.value = detail.questions.map((item) => ({
      questionId: item.questionId,
      stem: item.stem,
      answerMode: item.answerMode,
      bankName: item.bankName,
      score: Number(item.score),
    }))
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

async function submitForm() {
  const name = form.name.trim()
  const courseName = form.courseName.trim()
  if (!name) {
    ElMessage.warning('请输入考试名称')
    return
  }
  if (!courseName) {
    ElMessage.warning('请输入或选择课程名称')
    return
  }
  if (!form.durationMinutes || form.durationMinutes < 1 || form.durationMinutes > 1440) {
    ElMessage.warning('考试时长需在 1 到 1440 分钟之间')
    return
  }
  if (!form.startTime || !form.endTime) {
    ElMessage.warning('请选择开始时间和结束时间')
    return
  }
  if (form.endTime <= form.startTime) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  if (!form.classIds.length) {
    ElMessage.warning('请至少选择一个参加考试的班级')
    return
  }
  if (!selected.value.length) {
    ElMessage.warning('请至少选择一道题目')
    return
  }
  if (selected.value.some((item) => !item.score || item.score <= 0)) {
    ElMessage.warning('每道题的分值必须大于 0')
    return
  }
  saving.value = true
  try {
    const payload = {
      name,
      courseName,
      durationMinutes: form.durationMinutes,
      startTime: form.startTime,
      endTime: form.endTime,
      classIds: form.classIds,
      questions: selected.value.map((item) => ({ questionId: item.questionId, score: item.score })),
    }
    if (editingId.value) {
      await updateExam(editingId.value, payload)
      ElMessage.success('考试已更新')
      await router.push({ name: 'exam-detail', params: { id: editingId.value } })
    } else {
      const created = await createExam(payload)
      ElMessage.success('考试创建成功')
      await router.push({ name: 'exam-detail', params: { id: created.id } })
    }
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  // 先加载班级和课程选项，再进入编辑回填，避免回填课程名触发多余的题库请求。
  loading.value = true
  try {
    const [classList, courseList] = await Promise.all([listClasses(), listCourses()])
    classes.value = classList
    courses.value = courseList
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  }
  if (editingId.value) {
    await loadExam(editingId.value)
    await loadBanks()
    loading.value = false
  } else {
    loading.value = false
    await loadBanks()
  }
})
</script>

<template>
  <section class="create-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / EXAM</p>
        <h2>{{ editingId ? '编辑考试' : '创建考试' }}</h2>
        <p class="lead">考试只能使用自己创建的题目。未开始且无人交卷的考试可以修改；开始后不能再增删题目。</p>
        <p class="back"><RouterLink to="/modules/exam">← 返回考试列表</RouterLink></p>
      </div>
    </header>

    <div v-loading="loading" class="create-body">
      <div class="card">
        <h3>基本信息</h3>
        <form class="form" @submit.prevent="submitForm">
          <label class="field">
            <span>考试名称 <i>*</i></span>
            <ElInput v-model="form.name" maxlength="100" placeholder="例如 2026 秋季学期期末考试" />
          </label>
          <div class="two-cols">
            <label class="field">
              <span>课程名称 <i>*</i></span>
              <ElSelect
                v-model="form.courseName"
                filterable
                allow-create
                default-first-option
                placeholder="选择已有课程或直接输入"
                style="width: 100%"
              >
                <ElOption v-for="course in courses" :key="course" :label="course" :value="course" />
              </ElSelect>
              <small>用于按课程筛选考试，并过滤下方可选题库。</small>
            </label>
            <label class="field">
              <span>考试时长（分钟） <i>*</i></span>
              <ElInputNumber v-model="form.durationMinutes" :min="1" :max="1440" :step="5" controls-position="right" style="width: 100%" />
            </label>
          </div>
          <div class="two-cols">
            <label class="field">
              <span>开始时间 <i>*</i></span>
              <ElDatePicker
                v-model="form.startTime"
                type="datetime"
                value-format="YYYY-MM-DDTHH:mm:ss"
                placeholder="选择开始时间"
                style="width: 100%"
              />
            </label>
            <label class="field">
              <span>结束时间 <i>*</i></span>
              <ElDatePicker
                v-model="form.endTime"
                type="datetime"
                value-format="YYYY-MM-DDTHH:mm:ss"
                placeholder="选择结束时间"
                style="width: 100%"
              />
            </label>
          </div>
          <label class="field">
            <span>参加班级 <i>*</i></span>
            <ElSelect v-model="form.classIds" multiple collapse-tags collapse-tags-tooltip placeholder="选择参加考试的班级" style="width: 100%">
              <ElOption
                v-for="item in classes"
                :key="item.id"
                :label="`${item.grade} ${item.name}（${item.studentCount} 人）`"
                :value="item.id"
              />
            </ElSelect>
            <small>已选 {{ form.classIds.length }} 个班级，共约 {{ totalStudents }} 名学生。</small>
          </label>
        </form>
      </div>

      <div class="card">
        <h3>组卷选题</h3>
        <div class="pick-bar">
          <ElSelect v-model="pickBankId" placeholder="选择题库查看题目" clearable style="width: 320px" @change="loadPickQuestions">
            <ElOption
              v-for="bank in banks"
              :key="bank.id"
              :label="`${bank.typeName} · ${bank.name}（${answerModeLabels[bank.answerMode]}）`"
              :value="bank.id"
            />
          </ElSelect>
          <small v-if="!banks.length">当前课程下还没有题库，请先到题型题库模块建库录题。</small>
          <small v-else>只显示当前教师自己的题库{{ form.courseName ? `（课程：${form.courseName}）` : '' }}。</small>
        </div>

        <div v-if="pickBankId" v-loading="pickLoading" class="pick-list">
          <div v-if="pickQuestions.length" class="pick-items">
            <label v-for="question in pickQuestions" :key="question.id" class="pick-item" :class="{ picked: selectedIds.has(question.id) }">
              <input type="checkbox" :checked="selectedIds.has(question.id)" @change="togglePick(question)" />
              <div class="pick-meta">
                <strong>{{ question.stem }}</strong>
                <small>
                  {{ answerModeLabels[question.answerMode] }} · {{ difficultyLabels[question.difficulty] }} · 答案：{{ question.answer }}
                  <template v-if="question.options.length"> · {{ question.options.map((option) => `${option.key}.${option.content}`).join(' ') }}</template>
                </small>
              </div>
            </label>
          </div>
          <p v-else-if="!pickLoading" class="pick-empty">这个题库还没有题目。</p>
        </div>

        <div class="picked-head">
          <h4>已选题目（{{ selected.length }} 题，共 {{ totalScore }} 分）</h4>
        </div>
        <table v-if="selected.length" class="picked-table">
          <thead>
            <tr>
              <th>#</th>
              <th>题干</th>
              <th>作答方式</th>
              <th>所属题库</th>
              <th style="width: 130px">分值</th>
              <th style="width: 70px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(item, index) in selected" :key="item.questionId">
              <td>{{ index + 1 }}</td>
              <td class="stem">{{ item.stem }}</td>
              <td><ElTag size="small" effect="plain">{{ answerModeLabels[item.answerMode] }}</ElTag></td>
              <td>{{ item.bankName }}</td>
              <td>
                <ElInputNumber v-model="item.score" :min="0.5" :max="100" :step="0.5" :precision="2" size="small" controls-position="right" style="width: 100px" />
              </td>
              <td><button type="button" class="link-button danger" @click="removePicked(item.questionId)">移除</button></td>
            </tr>
          </tbody>
        </table>
        <p v-else class="pick-empty">还没选题。先在上面选择题库，再勾选要加入试卷的题目。</p>

        <div class="form-actions">
          <ElButton @click="router.push('/modules/exam')">取消</ElButton>
          <ElButton type="primary" :loading="saving" @click="submitForm">{{ editingId ? '保存修改' : '创建考试' }}</ElButton>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.create-page { display: flex; flex-direction: column; gap: 20px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 740px; margin: 8px 0 0; color: var(--muted); }
.back { margin: 10px 0 0; font-size: 12px; }
.back a { color: #177b96; font-weight: 700; }
.create-body { display: flex; flex-direction: column; gap: 18px; }
.card { padding: 22px 24px; background: rgba(255,255,255,.94); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
.card h3 { margin: 0 0 16px; font-size: 15px; color: var(--navy); }
.field { display: block; margin-bottom: 16px; }
.field > span { display: block; margin-bottom: 7px; font-size: 12px; font-weight: 700; color: #3b5264; }
.field i { font-style: normal; color: #c25c4a; }
.field small { display: block; margin-top: 6px; font-size: 11px; color: #8a979f; }
.two-cols { display: grid; grid-template-columns: 1fr 1fr; gap: 15px; }
.pick-bar { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; margin-bottom: 12px; }
.pick-bar small { font-size: 11px; color: #8a979f; }
.pick-list { max-height: 260px; margin-bottom: 16px; overflow-y: auto; border: 1px solid #e0eaf1; border-radius: 10px; background: #fafcfe; }
.pick-items { display: flex; flex-direction: column; }
.pick-item { display: flex; gap: 10px; align-items: flex-start; padding: 10px 12px; cursor: pointer; border-bottom: 1px solid #edf3f7; }
.pick-item:last-child { border-bottom: 0; }
.pick-item:hover { background: #f3f8fb; }
.pick-item.picked { background: #eaf5f9; }
.pick-item input { margin-top: 3px; width: 15px; height: 15px; cursor: pointer; accent-color: #1a7188; }
.pick-meta { min-width: 0; }
.pick-meta strong { display: block; font-size: 13px; font-weight: 600; color: var(--navy); line-height: 1.5; }
.pick-meta small { display: block; margin-top: 2px; font-size: 11px; color: #8a979f; }
.pick-empty { margin: 0; padding: 14px 4px; font-size: 12px; color: #8a979f; }
.picked-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.picked-head h4 { margin: 0; font-size: 13px; color: #2b667d; }
.picked-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.picked-table th { padding: 9px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
.picked-table td { padding: 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; vertical-align: middle; }
.picked-table td.stem { max-width: 380px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.link-button { padding: 3px 6px; font-size: 12px; color: #365d77; cursor: pointer; background: transparent; border: 0; border-radius: 6px; }
.link-button.danger { color: #b45345; }
.link-button.danger:hover { background: #fbeae7; }
.form-actions { display: flex; gap: 10px; justify-content: flex-end; margin-top: 18px; }
@media (max-width: 800px) { .two-cols { grid-template-columns: 1fr; } .card { padding: 18px 16px; } }
</style>
