<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  createAssignment, getAssignmentDetail, getAssignmentOptions, updateAssignment,
  type AssignmentDetail, type AssignmentOptions, type AssignmentSaveRequest,
} from '@/api/assignment'
import { getErrorMessage } from '@/api/http'

const props = defineProps<{ assignmentId: number | null }>()
const emit = defineEmits<{ close: []; saved: [result: AssignmentDetail] }>()
const visible = ref(true)
const loading = ref(true)
const saving = ref(false)
const loadError = ref('')
const saveError = ref('')
const options = ref<AssignmentOptions | null>(null)
const title = ref('')
const requirement = ref('')
const courseId = ref<number | null>(null)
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
const classId = ref<number | null>(null)
const startAt = ref('')
const deadline = ref('')
const hasSubmissions = ref(false)
const classOptions = computed(() => options.value?.classes.filter(item => item.courseId === courseId.value) ?? [])

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const [available, existing] = await Promise.all([
      getAssignmentOptions(),
      props.assignmentId === null ? Promise.resolve(null) : getAssignmentDetail(props.assignmentId),
    ])
    options.value = available
    if (existing) {
      const item = existing.assignment
      courseId.value = item.courseId
      knowledgeIds.value = existing.knowledge.flatMap(c=>c.points.map(p=>p.id))
      classId.value = item.classId
      title.value = item.title
      requirement.value = existing.requirement
      startAt.value = item.startAt
      deadline.value = item.deadline
      hasSubmissions.value = item.submittedCount > 0
    }
  } catch (error) {
    loadError.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
}

async function save() {
  if (loading.value || saving.value || loadError.value) return
  saveError.value = ''
  const name = title.value.trim()
  const instructions = requirement.value.trim()
  if (!courseId.value || !classId.value || !classOptions.value.some(item => item.id === classId.value)) {
    saveError.value = '请选择课程及该课程已关联的班级'
    return
  }
  if (!name || name.length > 100 || !instructions || instructions.length > 10000) {
    saveError.value = '请填写标题（1–100 字符）和要求（1–10000 字符）'
    return
  }
  if (!startAt.value || !deadline.value || deadline.value <= startAt.value) {
    saveError.value = '截止时间必须晚于开始时间'
    return
  }

  const payload: AssignmentSaveRequest = {
    knowledgeIds: knowledgeIds.value, courseId: courseId.value, classId: classId.value, title: name, requirement: instructions,
    startAt: startAt.value, deadline: deadline.value,
  }
  saving.value = true
  try {
    const result = props.assignmentId === null
      ? await createAssignment(payload)
      : await updateAssignment(props.assignmentId, payload)
    emit('saved', result)
  } catch (error) {
    saveError.value = getErrorMessage(error)
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <ElDialog v-model="visible" :title="assignmentId === null ? '新建作业' : '编辑作业'" width="min(92vw, 640px)"
    :close-on-click-modal="false" :close-on-press-escape="!saving" :show-close="!saving" @closed="emit('close')">
    <p v-if="loading" role="status">正在加载作业选项…</p>
    <div v-else-if="loadError" class="assignment-stack">
      <ElAlert :title="loadError" type="error" :closable="false" show-icon />
      <div><ElButton @click="load">重试</ElButton></div>
    </div>
    <form v-else class="assignment-stack" aria-label="作业设置" :aria-busy="saving" @submit.prevent="save">
      <div class="assignment-field">
        <label for="assignment-edit-course">课程（必选）</label>
        <ElSelect id="assignment-edit-course" v-model="courseId" filterable placeholder="选择课程"
          :disabled="saving || hasSubmissions" @change="classId = null; knowledgeIds = []">
          <ElOption v-for="item in options?.courses" :key="item.id" :label="item.name" :value="item.id" />
        </ElSelect>
      </div>
      <div class="assignment-field">
        <label for="assignment-edit-class">班级（必选）</label>
        <ElSelect id="assignment-edit-class" v-model="classId" filterable placeholder="选择该课程关联的班级"
          :disabled="saving || hasSubmissions || !classOptions.length">
          <ElOption v-for="item in classOptions" :key="item.id" :value="item.id"
            :label="`${item.grade} / ${item.major} / ${item.name}`" />
        </ElSelect>
        <span v-if="courseId && !classOptions.length" class="assignment-muted">该课程暂无可选班级，请先在课程管理中关联班级。</span>
        <span v-else-if="hasSubmissions" class="assignment-muted">已有提交，不可更换课程或班级。</span>
      </div>
      <div class="assignment-field">
        <span>关联知识点</span>
        <KnowledgeSelector v-model="knowledgeIds" :chapters="chapters" />
      </div>
      <div class="assignment-field">
        <label for="assignment-edit-title">作业标题（必填）</label>
        <ElInput id="assignment-edit-title" v-model="title" :maxlength="100" :disabled="saving" />
      </div>
      <div class="assignment-field">
        <label for="assignment-edit-requirement">作业要求（必填）</label>
        <ElInput id="assignment-edit-requirement" v-model="requirement" type="textarea" :rows="5"
          :maxlength="10000" :disabled="saving" show-word-limit />
      </div>
      <div class="assignment-times">
        <div class="assignment-field">
          <label for="assignment-edit-start">开始时间（北京时间）</label>
          <ElDatePicker id="assignment-edit-start" v-model="startAt" type="datetime"
            value-format="YYYY-MM-DD[T]HH:mm:ss" format="YYYY-MM-DD HH:mm:ss" :disabled="saving" />
        </div>
        <div class="assignment-field">
          <label for="assignment-edit-deadline">截止时间（北京时间）</label>
          <ElDatePicker id="assignment-edit-deadline" v-model="deadline" type="datetime"
            value-format="YYYY-MM-DD[T]HH:mm:ss" format="YYYY-MM-DD HH:mm:ss" :disabled="saving" />
        </div>
      </div>
      <ElAlert v-if="saveError" :title="saveError" type="error" :closable="false" show-icon />
      <div class="assignment-actions assignment-dialog-footer">
        <ElButton :disabled="saving" @click="visible = false">取消</ElButton>
        <ElButton type="primary" native-type="submit" :loading="saving">保存作业</ElButton>
      </div>
    </form>
  </ElDialog>
</template>
