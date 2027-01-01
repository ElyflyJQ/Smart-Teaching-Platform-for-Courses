<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getAssignmentOptions, listAssignments, type AssignmentDetail, type AssignmentFilters,
  type AssignmentListItem, type AssignmentOptions, type AssignmentStatus, type AssignmentSubmissionStatus,
} from '@/api/assignment'
import { getErrorMessage } from '@/api/http'
import AssignmentEditorDialog from './AssignmentEditorDialog.vue'
import AssignmentStatusTag from './AssignmentStatusTag.vue'
import { showAssignmentTime, statusDisplay, statusOptions } from './assignmentPresentation'

const props = defineProps<{ teacher: boolean }>()
const router = useRouter()
const size = 10
const page = ref(1)
const total = ref(0)
const rows = ref<AssignmentListItem[]>([])
const options = ref<AssignmentOptions | null>(null)
const courseId = ref<number | null>(null)
const classId = ref<number | null>(null)
const status = ref<AssignmentStatus | null>(null)
const submissionStatus = ref<AssignmentSubmissionStatus | null>(null)
const applied = ref<Omit<AssignmentFilters, 'page' | 'size'>>({})
const classOptions = computed(() => {
  const choices = options.value?.classes ?? []
  return [...new Map(choices.filter(item => !courseId.value || item.courseId === courseId.value)
    .map(item => [item.id, item])).values()]
})
const loading = ref(true)
const optionsLoading = ref(true)
const error = ref('')
const optionsError = ref('')
const editorOpen = ref(false)

async function loadOptions() {
  optionsError.value = ''
  optionsLoading.value = true
  try {
    options.value = await getAssignmentOptions()
  } catch (failure) {
    optionsError.value = getErrorMessage(failure)
  } finally {
    optionsLoading.value = false
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await listAssignments({ page: page.value, size, ...applied.value })
    rows.value = result.items
    total.value = result.total
  } catch (failure) {
    error.value = getErrorMessage(failure)
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  if (loading.value) return
  applied.value = {
    courseId: courseId.value || undefined,
    classId: classId.value || undefined,
    status: status.value || undefined,
    submissionStatus: submissionStatus.value || undefined,
  }
  page.value = 1
  void load()
}

function reset() {
  courseId.value = null
  classId.value = null
  status.value = null
  submissionStatus.value = null
  search()
}

function goToPage(next: number) {
  if (loading.value || page.value === next) return
  page.value = next
  void load()
}

function created(result: AssignmentDetail) {
  editorOpen.value = false
  ElMessage.success('作业已创建')
  void router.push({ name: 'assignment-shell', query: { assignmentId: result.assignment.id } })
}

onMounted(() => {
  void load()
  void loadOptions()
})
</script>

<template>
  <section class="assignment-page" aria-labelledby="assignment-heading">
    <header class="assignment-header">
      <div>
        <h2 id="assignment-heading">作业管理</h2>
        <p class="assignment-muted">{{ props.teacher ? '创建、编辑并批改课程作业，管理员可管理全部课程作业。' : '查看本班作业、提交文本并查看反馈。' }}</p>
      </div>
      <ElButton v-if="teacher" type="primary" @click="editorOpen = true">新建作业</ElButton>
    </header>

    <form class="assignment-panel assignment-stack" aria-label="作业列表筛选" @submit.prevent="search">
      <div class="assignment-filters">
        <div class="assignment-field">
          <label for="assignment-filter-course">课程</label>
          <ElSelect id="assignment-filter-course" v-model="courseId" clearable filterable placeholder="全部课程"
            :disabled="optionsLoading || !!optionsError" @change="classId = null">
            <ElOption v-for="item in options?.courses" :key="item.id" :label="item.name" :value="item.id" />
          </ElSelect>
        </div>
        <div class="assignment-field">
          <label for="assignment-filter-class">班级</label>
          <ElSelect id="assignment-filter-class" v-model="classId" clearable filterable placeholder="全部班级"
            :disabled="optionsLoading || !!optionsError">
            <ElOption v-for="item in classOptions" :key="item.id"
              :label="`${item.grade} / ${item.major} / ${item.name}`" :value="item.id" />
          </ElSelect>
        </div>
        <div class="assignment-field">
          <label for="assignment-filter-status">作业状态</label>
          <ElSelect id="assignment-filter-status" v-model="status" clearable placeholder="全部时段">
            <ElOption v-for="item in statusOptions" :key="item" :label="statusDisplay[item].label" :value="item" />
          </ElSelect>
        </div>
        <div class="assignment-field">
          <label for="assignment-filter-submission">提交状态</label>
          <ElSelect id="assignment-filter-submission" v-model="submissionStatus" clearable placeholder="不限提交状态">
            <ElOption :label="teacher ? '已有学生提交' : '我已提交'" value="SUBMITTED" />
            <ElOption :label="teacher ? '尚无人提交' : '我未提交'" value="NOT_SUBMITTED" />
          </ElSelect>
        </div>
        <div class="assignment-actions">
          <ElButton type="primary" native-type="submit" :disabled="loading">筛选</ElButton>
          <ElButton :disabled="loading" @click="reset">重置</ElButton>
        </div>
      </div>
      <div v-if="optionsError" class="assignment-actions">
        <ElAlert :title="`课程与班级选项加载失败：${optionsError}`" type="error" :closable="false" />
        <ElButton @click="loadOptions">重试选项</ElButton>
      </div>
    </form>

    <div class="assignment-panel">
      <div v-if="error" class="assignment-stack">
        <ElAlert :title="error" type="error" :closable="false" show-icon />
        <div><ElButton @click="load">重试列表</ElButton></div>
      </div>
      <div v-else v-loading="loading" :aria-busy="loading">
        <ElTable :data="rows" row-key="id" stripe>
          <ElTableColumn prop="title" label="作业名称" min-width="160" show-overflow-tooltip />
          <ElTableColumn prop="courseName" label="课程" min-width="120" show-overflow-tooltip />
          <ElTableColumn prop="className" label="班级" min-width="112" show-overflow-tooltip />
          <ElTableColumn label="截止时间" min-width="170">
            <template #default="{ row }">{{ showAssignmentTime(row.deadline) }}</template>
          </ElTableColumn>
          <ElTableColumn label="作业状态" width="96">
            <template #default="{ row }"><AssignmentStatusTag :status="row.status" /></template>
          </ElTableColumn>
          <ElTableColumn label="已提交 / 总人数" min-width="132">
            <template #default="{ row }">{{ row.submittedCount }} / {{ row.studentCount }}</template>
          </ElTableColumn>
          <ElTableColumn v-if="!teacher" label="我的提交" width="96">
            <template #default="{ row }">{{ row.mySubmitted ? '已提交' : '未提交' }}</template>
          </ElTableColumn>
          <ElTableColumn label="操作" min-width="108">
            <template #default="{ row }">
              <RouterLink class="assignment-link" :to="{ name: 'assignment-shell', query: { assignmentId: row.id } }">
                {{ teacher ? '详情与批改' : '查看作业' }}
              </RouterLink>
            </template>
          </ElTableColumn>
          <template #empty>
            <span v-if="loading">正在加载作业…</span>
            <ElEmpty v-else :image-size="72" description="暂无满足条件的作业" />
          </template>
        </ElTable>
        <div v-if="total > 0" class="assignment-pagination">
          <span class="assignment-muted">共 {{ total }} 项 · 时间为北京时间</span>
          <ElPagination v-if="total > size" :current-page="page" :page-size="size" :total="total"
            :disabled="loading" layout="prev, pager, next" @current-change="goToPage" />
        </div>
      </div>
    </div>

    <AssignmentEditorDialog v-if="editorOpen" :assignment-id="null" @close="editorOpen = false" @saved="created" />
  </section>
</template>
