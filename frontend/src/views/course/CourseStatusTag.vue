<script setup lang="ts">
import type { CourseStatus } from '@/api/course'

defineProps<{ status: CourseStatus }>()

const statusInfo = {
  DRAFT: { label: '草稿', type: 'info' },
  ACTIVE: { label: '已发布', type: 'success' },
  ARCHIVED: { label: '已归档', type: 'warning' },
} as const satisfies Record<CourseStatus, { label: string; type: 'info' | 'success' | 'warning' }>
</script>

<template>
  <ElTag :type="statusInfo[status]?.type ?? 'info'">{{ statusInfo[status]?.label ?? status }}</ElTag>
</template>
