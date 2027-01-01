<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import ModuleShell from '@/components/ModuleShell.vue'
import { useAuthStore } from '@/stores/auth'
import CourseDetailView from './CourseDetailView.vue'
import CourseListView from './CourseListView.vue'

const auth = useAuthStore()
const route = useRoute()
// 在课程模块内切换详情，可直接刷新或分享链接，不修改公共路由。
const detailRequested = computed(() => route.query.courseId !== undefined)
const courseId = computed(() => {
  const value = route.query.courseId
  if (typeof value !== 'string' || !/^[1-9]\d*$/.test(value)) return null
  const id = Number(value)
  return Number.isSafeInteger(id) ? id : null
})
</script>

<template>
  <template v-if="auth.hasRole('TEACHER', 'ADMIN')">
    <CourseDetailView v-if="detailRequested" :key="courseId ?? 'invalid'" :course-id="courseId" />
    <CourseListView v-else />
  </template>
  <ModuleShell v-else module-key="course" />
</template>
