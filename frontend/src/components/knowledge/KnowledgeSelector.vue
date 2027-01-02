<script setup lang="ts">
export interface Chapter {
  id: number
  name: string
  points: { id: number; name: string; description: string }[]
}
defineProps<{ chapters: Chapter[] }>()
const ids = defineModel<number[]>({ required: true })
</script>

<template>
  <el-select v-model="ids" multiple filterable clearable placeholder="选择关联知识点">
    <el-option-group v-for="c in chapters" :key="c.id" :label="c.name">
      <el-option v-for="p in c.points" :key="p.id" :value="p.id" :label="p.name" />
    </el-option-group>
  </el-select>
</template>
