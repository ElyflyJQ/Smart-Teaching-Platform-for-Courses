<script setup lang="ts">
import type { AssignmentStatus } from '@/api/assignment'
import { statusDisplay } from './assignmentPresentation'

defineProps<{ status: AssignmentStatus }>()
</script>

<template>
  <ElTag :type="statusDisplay[status].type">{{ statusDisplay[status].label }}</ElTag>
</template>
