<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { api, getErrorMessage } from '@/api/http'
const selected = defineModel<number>()
const options = ref<{id:number;name:string}[]>([])
const route = useRoute()
const message = ref('正在加载课程…')
onMounted(async () => {
  try {
    options.value = await api.get('/knowledge/courses')
    selected.value = options.value.find(c => c.id === Number(route.query.courseId))?.id ?? options.value[0]?.id
    message.value = '没有可访问的课程，请先建课或加入关联班级'
  } catch (e) { message.value = getErrorMessage(e) }
})
</script>
<template>
  <el-select v-if="options.length" v-model="selected" filterable aria-label="所属课程" style="margin:12px 0">
    <el-option v-for="c in options" :key="c.id" :label="c.name + ' · #' + c.id" :value="c.id" />
  </el-select>
  <el-alert v-else :title="message" :closable="false" />
</template>
