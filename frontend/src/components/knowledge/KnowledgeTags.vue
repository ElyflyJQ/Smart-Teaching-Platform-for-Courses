<script setup lang="ts">
import { computed } from 'vue'
import type { Chapter } from './KnowledgeSelector.vue'
const props = defineProps<{ chapters: Chapter[]; ids: number[] }>()
const points = computed(() => props.chapters.flatMap(c => c.points).filter(p => props.ids.includes(p.id)))
</script>

<template>
  <el-space wrap>
    <el-tag v-for="p in points" :key="p.id" :title="p.description">{{ p.name }}</el-tag>
  </el-space>
</template>
