<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { changeCourseStatus, deleteCourse, listMyCourses, type CourseListItem, type CourseStatusTarget } from '@/api/course'
import { getErrorMessage } from '@/api/http'
import CourseDraftDialog from './CourseDraftDialog.vue'
import CourseStatusTag from './CourseStatusTag.vue'

const pageSize = 10
const page = ref(1)
const total = ref(0)
const courses = ref<CourseListItem[]>([])
const keywordInput = ref('')
const appliedKeyword = ref('')
const loading = ref(true)
const errorMessage = ref('')
const draftOpen = ref(false)
const draftId = ref<number | null>(null)
const pendingId = ref<number | null>(null)
const actionError = ref('')

async function loadCourses() {
  loading.value = true
  errorMessage.value = ''
  try {
    const params = {
      page: page.value,
      size: pageSize,
      keyword: appliedKeyword.value || undefined,
    }
    let result = await listMyCourses(params)
    // 删除某一页的最后一条时回到仍有数据的最后一页。
    const lastPage = Math.max(1, Math.ceil(result.total / pageSize))
    if (page.value > lastPage) {
      page.value = lastPage
      result = await listMyCourses({ ...params, page: lastPage })
    }
    courses.value = result.items
    total.value = result.total
  } catch (error) {
    courses.value = []
    total.value = 0
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
}

function search() {
  if (loading.value || pendingId.value !== null) return
  appliedKeyword.value = keywordInput.value.trim()
  page.value = 1
  void loadCourses()
}

function resetSearch() {
  keywordInput.value = ''
  search()
}

function goToPage(nextPage: number) {
  if (loading.value || pendingId.value !== null || nextPage === page.value) return
  page.value = nextPage
  void loadCourses()
}

function openDraftDialog(courseId: number | null = null) {
  draftId.value = courseId
  draftOpen.value = true
}

async function onDraftSaved() {
  draftOpen.value = false
  actionError.value = ''
  if (draftId.value === null) {
    ElMessage.success('课程草稿已创建')
    keywordInput.value = ''
    appliedKeyword.value = ''
    page.value = 1
  } else {
    ElMessage.success('课程草稿已保存')
  }
  await loadCourses()
}

async function runCourseAction(course: CourseListItem, target: CourseStatusTarget | 'DELETE') {
  if (pendingId.value !== null || loading.value) return
  const action = target === 'DELETE' ? '删除' : target === 'ACTIVE' ? '发布' : '归档'
  const hint = target === 'DELETE' ? '此操作不可恢复。' : '状态变更后不可回退。'
  actionError.value = ''
  pendingId.value = course.id
  try {
    try {
      await ElMessageBox.confirm(`确定${action}「${course.name}」？${hint}`, `${action}课程`, {
        type: 'warning',
        confirmButtonText: action,
        cancelButtonText: '取消',
      })
    } catch {
      return
    }
    try {
      if (target === 'DELETE') {
        await deleteCourse(course.id)
      } else {
        await changeCourseStatus(course.id, target)
      }
    } catch (error) {
      actionError.value = `${action}失败：${getErrorMessage(error)}`
      return
    }
    ElMessage.success(`课程已${action}`)
    await loadCourses()
  } finally {
    pendingId.value = null
  }
}

onMounted(loadCourses)
</script>

<template>
  <section class="course-page" aria-labelledby="course-heading">
    <header class="course-heading">
      <div>
        <p class="eyebrow">教师工作台</p>
        <h2 id="course-heading">我的课程</h2>
        <p class="description">查看你负责的课程，按名称搜索并查看课程状态。</p>
      </div>
      <ElButton type="primary" :disabled="loading || pendingId !== null" @click="openDraftDialog()">新建课程</ElButton>
    </header>

    <div class="course-panel">
      <form class="course-filters" role="search" aria-label="搜索我的课程" @submit.prevent="search">
        <div class="filter-field">
          <label for="course-keyword">课程名称</label>
          <ElInput
            id="course-keyword"
            v-model="keywordInput"
            placeholder="输入课程名称"
            :maxlength="100"
            :disabled="loading || pendingId !== null"
            clearable
          />
        </div>
        <div class="filter-actions">
          <ElButton type="primary" native-type="submit" :disabled="loading || pendingId !== null">搜索</ElButton>
          <ElButton :disabled="loading || pendingId !== null" @click="resetSearch">重置</ElButton>
        </div>
      </form>

      <ElAlert v-if="actionError" class="action-error" :title="actionError" type="error" show-icon @close="actionError = ''" />
      <div v-if="errorMessage" class="load-error">
        <ElAlert :title="errorMessage" type="error" :closable="false" show-icon />
        <ElButton @click="loadCourses">重试</ElButton>
      </div>

      <div v-else v-loading="loading" class="course-results" :aria-busy="loading">
        <ElTable :data="courses" row-key="id" stripe>
          <ElTableColumn prop="name" label="课程名称" min-width="160" show-overflow-tooltip />
          <ElTableColumn label="状态" width="100">
            <template #default="{ row }">
              <CourseStatusTag :status="row.status" />
            </template>
          </ElTableColumn>
          <ElTableColumn label="操作" min-width="204">
            <template #default="{ row }">
              <div class="row-actions">
                <RouterLink class="detail-link" :to="{ name: 'course-shell', query: { courseId: row.id } }">详情</RouterLink>
                <ElButton
                  v-if="row.status === 'DRAFT'"
                  link
                  type="primary"
                  :disabled="pendingId !== null"
                  @click="openDraftDialog(row.id)"
                >编辑</ElButton>
                <ElButton
                  v-if="row.status === 'DRAFT'"
                  link
                  type="primary"
                  :disabled="pendingId !== null"
                  @click="runCourseAction(row, 'ACTIVE')"
                >发布</ElButton>
                <ElButton
                  v-if="row.status === 'ACTIVE'"
                  link
                  type="warning"
                  :disabled="pendingId !== null"
                  @click="runCourseAction(row, 'ARCHIVED')"
                >归档</ElButton>
                <ElButton link type="danger" :disabled="pendingId !== null" @click="runCourseAction(row, 'DELETE')">删除</ElButton>
              </div>
            </template>
          </ElTableColumn>
          <template #empty>
            <span v-if="loading">正在加载课程…</span>
            <ElEmpty
              v-else
              :image-size="76"
              :description="appliedKeyword ? '没有匹配的课程' : '暂无课程'"
            />
          </template>
        </ElTable>

        <div v-if="total > 0" class="course-pagination">
          <span class="course-count" aria-live="polite">共 {{ total }} 门课程</span>
          <ElPagination
            v-if="total > pageSize"
            :current-page="page"
            :page-size="pageSize"
            :total="total"
            :pager-count="5"
            :disabled="loading || pendingId !== null"
            layout="prev, pager, next"
            prev-text="上一页"
            next-text="下一页"
            @current-change="goToPage"
          />
        </div>
      </div>
    </div>

    <CourseDraftDialog v-if="draftOpen" :course-id="draftId" @close="draftOpen = false" @saved="onDraftSaved" />
  </section>
</template>

<style scoped>
.course-page {
  display: grid;
  gap: 20px;
  min-width: 0;
}

.course-heading {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
}

.course-heading h2 {
  margin: 0;
  color: var(--deep-navy);
  font-size: 26px;
}

.eyebrow {
  margin: 0 0 4px;
  color: var(--blue);
  font-size: 13px;
  font-weight: 700;
}

.description {
  margin: 4px 0 0;
  color: var(--muted);
}

.course-panel {
  min-width: 0;
  padding: clamp(12px, 3vw, 24px);
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
}

.course-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: end;
  gap: 12px;
  margin-bottom: 20px;
}

.filter-field {
  display: grid;
  gap: 5px;
  width: min(100%, 320px);
  font-size: 14px;
  font-weight: 600;
}

.filter-actions,
.course-pagination {
  display: flex;
  align-items: center;
}

.course-pagination {
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 8px 12px;
  padding-top: 14px;
}

.course-count {
  color: var(--muted);
  font-size: 14px;
}

.load-error {
  display: grid;
  justify-items: start;
  gap: 12px;
}

.action-error {
  margin-bottom: 12px;
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
}

.row-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.detail-link {
  color: var(--el-color-primary);
}
</style>
