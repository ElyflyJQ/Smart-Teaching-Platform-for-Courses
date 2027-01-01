<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AssignmentDetailView from './AssignmentDetailView.vue'
import AssignmentListView from './AssignmentListView.vue'
import './assignment.css'

const auth = useAuthStore()
const route = useRoute()
const showDetail = computed(() => route.query.assignmentId !== undefined)
const assignmentId = computed(() => {
  const value = route.query.assignmentId
  if (typeof value !== 'string' || !/^[1-9]\d*$/.test(value)) return null
  const number = Number(value)
  return Number.isSafeInteger(number) ? number : null
})
</script>

<template>
  <template v-if="auth.hasRole('TEACHER', 'STUDENT', 'ADMIN')">
    <AssignmentDetailView
      v-if="showDetail"
      :key="assignmentId ?? 'invalid'"
      :assignment-id="assignmentId"
      :teacher="auth.hasRole('TEACHER', 'ADMIN')"
    />
    <AssignmentListView v-else :teacher="auth.hasRole('TEACHER', 'ADMIN')" />
  </template>
  <ElResult v-else icon="warning" title="无权访问作业管理" sub-title="此模块仅向教师、学生和管理员开放。" />
</template>
