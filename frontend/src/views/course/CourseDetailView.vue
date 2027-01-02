<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { RouterLink } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getCourseDetail, type CourseDetail } from '@/api/course'
import { getErrorMessage } from '@/api/http'
import CourseDraftDialog from './CourseDraftDialog.vue'
import CourseStatusTag from './CourseStatusTag.vue'

const auth = useAuthStore()
const props = defineProps<{ courseId: number | null }>()
const loading = ref(true)
const errorMessage = ref('')
const course = ref<CourseDetail | null>(null)
const editing = ref(false)

async function loadCourse() {
  if (props.courseId === null) {
    errorMessage.value = '课程 ID 无效，请返回课程列表重新选择。'
    loading.value = false
    return
  }
  loading.value = true
  errorMessage.value = ''
  try {
    course.value = await getCourseDetail(props.courseId)
  } catch (error) {
    course.value = null
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
}

function onDraftSaved(saved: CourseDetail) {
  course.value = saved
  editing.value = false
  ElMessage.success('课程草稿已保存')
}

onMounted(loadCourse)
</script>

<template>
  <section class="detail-page" aria-labelledby="course-detail-heading">
    <header class="detail-header">
      <div>
        <RouterLink class="back-link" :to="{ name: 'course-shell' }">返回课程列表</RouterLink>
        <h2 id="course-detail-heading">{{ course?.name ?? '课程详情' }}</h2>
      </div>
      <ElButton v-if="course?.status === 'DRAFT'" type="primary" @click="editing = true">编辑草稿</ElButton>
    </header>

    <p v-if="loading" role="status">正在加载课程详情…</p>
    <div v-else-if="errorMessage" class="panel detail-error">
      <ElAlert :title="errorMessage" type="error" :closable="false" show-icon />
      <div v-if="courseId !== null"><ElButton @click="loadCourse">重试</ElButton></div>
    </div>
    <template v-else-if="course">
      <div v-if="auth.role==='TEACHER'" class="course-actions">
        <RouterLink :to="{path: '/modules/knowledge',query:{courseId:course.id}}">课程知识图谱</RouterLink>
        <RouterLink :to="{path:'/modules/experiment',query:{courseId:course.id}}">实验与评测</RouterLink>
      </div>
      <section class="panel">
        <h3>课程信息</h3>
        <dl>
          <dt>状态</dt>
          <dd><CourseStatusTag :status="course.status" /></dd>
          <dt>授课教师</dt>
          <dd>{{ course.teacherName ?? '暂无教师姓名' }}</dd>
          <dt>关联班级</dt>
          <dd>
            <ul v-if="course.classes.length" class="class-list">
              <li v-for="item in course.classes" :key="item.id">{{ item.grade }} / {{ item.major }} / {{ item.name }}</li>
            </ul>
            <span v-else class="empty-text">暂无关联班级</span>
          </dd>
        </dl>
      </section>

      <section class="panel">
        <h3>课程大纲</h3>
        <p v-if="course.outline" class="course-summary">{{ course.outline }}</p>
        <p v-else class="empty-text">暂无课程大纲</p>
      </section>

      <section class="panel">
        <h3>课程介绍</h3>
        <!-- 服务端对写入和读取都做白名单清洗；不把表单输入直接交给 v-html。 -->
        <div v-if="course.introHtml" class="course-intro" v-html="course.introHtml"></div>
        <p v-else class="empty-text">暂无课程介绍</p>
      </section>

      <div class="history-panels">
        <section class="panel">
          <h3>历史作业</h3>
          <ul v-if="course.assignmentHistory.length">
            <li v-for="item in course.assignmentHistory" :key="item.id">{{ item.title }}</li>
          </ul>
          <p v-else class="empty-text">暂无历史作业。</p>
        </section>
        <section class="panel">
          <h3>历史考试</h3>
          <ul v-if="course.examHistory.length">
            <li v-for="item in course.examHistory" :key="item.id">{{ item.title }}</li>
          </ul>
          <p v-else class="empty-text">考试模块尚未接入，暂不展示历史记录。</p>
        </section>
      </div>
    </template>

    <CourseDraftDialog v-if="editing" :course-id="courseId" @close="editing = false" @saved="onDraftSaved" />
  </section>
</template>

<style scoped>
.detail-page {
  display: grid;
  gap: 16px;
  min-width: 0;
}

.detail-header {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: end;
  justify-content: space-between;
}

.detail-header h2 {
  margin: 6px 0 0;
  overflow-wrap: anywhere;
  color: var(--deep-navy);
}

.back-link { color: var(--el-color-primary); }

.panel {
  min-width: 0;
  padding: clamp(12px, 3vw, 24px);
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
}

.panel h3 { margin: 0 0 12px; }
.panel p:last-child { margin-bottom: 0; }
.detail-error { display: grid; gap: 12px; }
.empty-text { color: var(--muted); }
.course-summary { white-space: pre-wrap; }
.course-intro { white-space: pre-line; }
.course-summary, .course-intro { overflow-wrap: anywhere; }
.course-intro :deep(pre) { overflow-x: auto; white-space: pre; }

dl {
  display: grid;
  grid-template-columns: max-content minmax(0, 1fr);
  gap: 12px 20px;
  align-items: start;
  margin: 0;
}

dt { color: var(--muted); }
dd { margin: 0; overflow-wrap: anywhere; }
.class-list { margin: 0; padding-left: 1.25em; }

.history-panels {
  display: grid;
  gap: 16px;
  grid-template-columns: repeat(auto-fit, minmax(min(260px, 100%), 1fr));
}
</style>
