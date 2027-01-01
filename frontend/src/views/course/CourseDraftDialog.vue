<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { ElInput } from 'element-plus'
import {
  createCourseDraft,
  getCourseDetail,
  updateCourseDraft,
  type CourseClass,
  type CourseDetail,
  type CourseDraftRequest,
} from '@/api/course'
import { getErrorMessage } from '@/api/http'
import { listClasses } from '@/api/schoolclass'

const props = defineProps<{ courseId: number | null }>()
const emit = defineEmits<{ close: []; saved: [course: CourseDetail] }>()

const maxName = 100
const maxOutline = 10_000
const maxIntro = 50_000
const maxClasses = 100
const editing = computed(() => props.courseId !== null)
const visible = ref(true)
const name = ref('')
const outline = ref('')
const introHtml = ref('')
const introInput = ref<InstanceType<typeof ElInput>>()
const classIds = ref<number[]>([])
const classOptions = ref<CourseClass[]>([])
const loadingClasses = ref(true)
const loadingDetail = ref(editing.value)
const saving = ref(false)
const formError = ref('')
const classError = ref('')
const detailError = ref('')
const editable = computed(() => !loadingDetail.value && !detailError.value && !saving.value)

async function loadClasses() {
  loadingClasses.value = true
  classError.value = ''
  try {
    classOptions.value = await listClasses()
  } catch (error) {
    classError.value = getErrorMessage(error)
  } finally {
    loadingClasses.value = false
  }
}

async function loadDraft() {
  if (props.courseId === null) return
  loadingDetail.value = true
  detailError.value = ''
  try {
    const draft = await getCourseDetail(props.courseId)
    if (draft.status !== 'DRAFT') {
      detailError.value = '只有草稿课程可以编辑，请关闭弹窗后刷新。'
      return
    }
    name.value = draft.name
    outline.value = draft.outline ?? ''
    introHtml.value = draft.introHtml ?? ''
    classIds.value = draft.classes.map((item) => item.id)
  } catch (error) {
    detailError.value = getErrorMessage(error)
  } finally {
    loadingDetail.value = false
  }
}

/** 将选中的文字加入允许的排版标签，仍由服务端统一清洗 HTML。 */
async function formatIntro(open: string, close: string) {
  const field = introInput.value?.textarea
  if (!field || !editable.value) return
  if (introHtml.value.length + open.length + close.length > maxIntro) {
    formError.value = '课程介绍最多 50000 个字符'
    return
  }
  const start = field.selectionStart
  const end = field.selectionEnd
  introHtml.value = introHtml.value.slice(0, start) + open +
    introHtml.value.slice(start, end) + close + introHtml.value.slice(end)
  await nextTick()
  field.focus()
  field.setSelectionRange(start + open.length, end + open.length)
}

async function saveDraft() {
  if (!visible.value || !editable.value || loadingClasses.value || classError.value) return
  const cleanName = name.value.trim()
  formError.value = ''
  if (!cleanName) {
    formError.value = '请输入课程名称'
    return
  }
  if (cleanName.length > maxName || outline.value.length > maxOutline || introHtml.value.length > maxIntro ||
      classIds.value.length > maxClasses) {
    formError.value = '名称最多 100 字符，大纲最多 10000 字符，介绍最多 50000 字符，最多关联 100 个班级'
    return
  }

  const payload: CourseDraftRequest = {
    name: cleanName,
    outline: outline.value.trim() || null,
    introHtml: introHtml.value.trim() || null,
    classIds: [...classIds.value],
  }
  saving.value = true
  try {
    const course = props.courseId === null
      ? await createCourseDraft(payload)
      : await updateCourseDraft(props.courseId, payload)
    emit('saved', course)
  } catch (error) {
    formError.value = getErrorMessage(error)
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  void loadDraft()
  void loadClasses()
})
</script>

<template>
  <ElDialog
    v-model="visible"
    :title="editing ? '编辑课程草稿' : '新建课程草稿'"
    width="min(92vw, 620px)"
    :close-on-click-modal="false"
    :close-on-press-escape="!saving"
    :show-close="!saving"
    @closed="emit('close')"
  >
    <p v-if="loadingDetail" role="status">正在加载草稿…</p>
    <div v-else-if="detailError" class="draft-field">
      <ElAlert :title="detailError" type="error" :closable="false" show-icon />
      <div><ElButton @click="loadDraft">重新加载草稿</ElButton></div>
    </div>
    <form v-else class="draft-form" aria-label="课程草稿信息" :aria-busy="saving" @submit.prevent="saveDraft">
      <div class="draft-field">
        <label for="draft-course-name">课程名称（必填）</label>
        <ElInput
          id="draft-course-name"
          v-model="name"
          placeholder="输入课程名称"
          :maxlength="maxName"
          :disabled="saving"
          aria-required="true"
        />
      </div>
      <div class="draft-field">
        <label for="draft-course-outline">课程大纲（选填）</label>
        <ElInput
          id="draft-course-outline"
          v-model="outline"
          type="textarea"
          :rows="3"
          placeholder="可填写课程目标或教学安排"
          :maxlength="maxOutline"
          :disabled="saving"
          show-word-limit
        />
      </div>
      <div class="draft-field">
        <label for="draft-course-intro">课程介绍（选填）</label>
        <div class="format-actions" aria-label="插入课程介绍格式">
          <ElButton size="small" :disabled="saving" @click="formatIntro('<h3>', '</h3>')">小标题</ElButton>
          <ElButton size="small" :disabled="saving" @click="formatIntro('<p>', '</p>')">段落</ElButton>
          <ElButton size="small" :disabled="saving" @click="formatIntro('<strong>', '</strong>')">加粗</ElButton>
          <ElButton size="small" :disabled="saving" @click="formatIntro('<ul><li>', '</li></ul>')">列表</ElButton>
        </div>
        <ElInput
          id="draft-course-intro"
          ref="introInput"
          v-model="introHtml"
          type="textarea"
          :rows="5"
          :maxlength="maxIntro"
          :disabled="saving"
          aria-describedby="draft-intro-help"
          show-word-limit
        />
        <span id="draft-intro-help" class="field-hint">可写纯文本或用上方按钮插入 HTML 格式；保存后在详情页查看效果。</span>
      </div>
      <div class="draft-field">
        <label for="draft-course-classes">关联班级（选填）</label>
        <ElSelect
          id="draft-course-classes"
          v-model="classIds"
          filterable
          multiple
          clearable
          :multiple-limit="maxClasses"
          :loading="loadingClasses"
          :disabled="saving || loadingClasses || !!classError"
          placeholder="按年级、专业或班名搜索"
        >
          <ElOption
            v-for="item in classOptions"
            :key="item.id"
            :label="`${item.grade} / ${item.major} / ${item.name}`"
            :value="item.id"
          />
        </ElSelect>
        <div v-if="classError" class="draft-field">
          <ElAlert :title="`班级列表加载失败：${classError}`" type="error" :closable="false" show-icon />
          <div><ElButton @click="loadClasses">重试班级列表</ElButton></div>
        </div>
        <span v-else-if="!loadingClasses && !classOptions.length" class="field-hint">暂无可关联的班级，可以先保存草稿。</span>
      </div>
      <ElAlert v-if="formError" :title="formError" type="error" :closable="false" show-icon />
      <div class="draft-actions">
        <ElButton :disabled="saving" @click="visible = false">取消</ElButton>
        <ElButton
          type="primary"
          native-type="submit"
          :disabled="loadingClasses || !!classError"
          :loading="saving"
        >{{ editing ? '保存草稿' : '创建草稿' }}</ElButton>
      </div>
    </form>
  </ElDialog>
</template>

<style scoped>
.draft-form,
.draft-field {
  display: grid;
  min-width: 0;
}

.draft-form { gap: 16px; }
.draft-field { gap: 6px; }
.draft-field > label { font-weight: 600; }
.field-hint { color: var(--muted); font-size: 13px; }

.format-actions,
.draft-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.format-actions :deep(.el-button + .el-button),
.draft-actions :deep(.el-button + .el-button) { margin-left: 0; }
.draft-actions { justify-content: flex-end; }
</style>
