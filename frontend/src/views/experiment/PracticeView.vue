<script setup lang="ts">
import { computed, watch, onMounted, onUnmounted, ref } from 'vue'
import { api, getErrorMessage } from '@/api/http'
import { ElMessage } from 'element-plus'

import CppEditor from './CppEditor.vue'
import type { Chapter } from '@/components/knowledge/KnowledgeSelector.vue'
import CoursePicker from '@/components/knowledge/CoursePicker.vue'
const courseId = ref<number>()
interface Problem { courseId:number; chapters: Chapter[]; id: number; title: string; requirements: string }
interface Workspace { problems: Problem[]; programs: string[]; isolated: boolean; enabled: boolean }
interface Submission { id: number; source: string; status: string; verdict: string; message: string; time: string }
const data = ref<Workspace>({ problems: [], programs: [], isolated: false, enabled: false })
const selected = ref<number>()
const options = computed(() => data.value.problems.filter(p=>p.courseId===courseId.value))
const problem = computed(() => data.value.problems.find(p => p.id === selected.value))
const drafts = ref<Record<number,string>>({})
const history = ref<Submission[]>([])
const submitting = ref(false)
let timer: number | undefined
let version = 0
async function refresh() {
  const seq = ++version
  clearTimeout(timer)
  if (!selected.value) return
  try {
    const rows = await api.get<Submission[]>('/practice/' + selected.value)
    if (seq !== version) return
    history.value = rows
    if (rows.some(s => ['RUNNING','PENDING'].includes(s.status))) timer = window.setTimeout(refresh, 1200)
  } catch (e) { ElMessage.error(getErrorMessage(e)) }
}
onUnmounted(() => { version++; clearTimeout(timer) })
watch(options, list => {
  history.value = []
  selected.value = list[0]?.id
  refresh()
})
onMounted(async () => {
  try {
    data.value = await api.get<Workspace>('/practice')

  } catch (e) { ElMessage.error(getErrorMessage(e)) }
})
async function submit() {
  if (!selected.value || submitting.value) return
  submitting.value = true
  try {
    await api.post('/practice/' + selected.value, { source: drafts.value[selected.value] })
    await refresh()
  } catch (e) { ElMessage.error(getErrorMessage(e)) }
  finally { submitting.value = false }
}
</script>
<template>
  <section>
    <h2>我的编程实验</h2>
    <CoursePicker v-model="courseId" />
    <el-empty v-if="!problem" description="尚未收到实验，请联系教师按学号分配" />
    <template v-else>
      <el-select v-model="selected" @change="history=[]; refresh()">
        <el-option v-for="p in options" :key="p.id" :label="p.title" :value="p.id" />
      </el-select>
      <p>{{ problem.requirements }}</p>
      <details v-for="c in problem.chapters" :key="c.id"><summary>相关知识 · {{ c.name }}</summary>
        <p v-for="point in c.points" :key="point.id"><b>{{ point.name }}</b> {{ point.description }}</p>
      </details>
      <el-alert :closable="false" :title="data.isolated ? 'C++14 独立容器评测 · 每组限时 2 秒 · 内存 384 MB' : data.enabled ? '本机演示仅执行两个预设示例。自编代码只保存，不自动运行。' : '评测未启用，代码只保存。'" />
      <header>
        <strong>C++14</strong>
        <el-button v-for="(code,i) in (data.isolated ? [] : data.programs)" :key="i" @click="drafts[problem.id]=code">
          {{ i ? '填入输出 0 示例' : '填入两数求和示例' }}
        </el-button>
      </header>
      <CppEditor :key="problem.id" v-model="drafts[problem.id]" />
      <small>{{ drafts[problem.id]?.length || 0 }} / 16000 字符　</small>
      <el-button type="primary" :loading="submitting" :disabled="!drafts[problem.id]?.trim() || drafts[problem.id].length > 16000" @click="submit">
        {{ data.isolated || data.enabled && data.programs.includes(drafts[problem.id]?.trim()) ? '提交评测' : '保存提交' }}
      </el-button>
      <h3>最近 30 次提交</h3>
      <details v-for="s in history" :key="s.id">
        <summary><el-tag :type="s.verdict==='AC'?'success':s.status==='FAILED'?'danger':'info'">{{ s.verdict || s.status }}</el-tag>
          {{ s.time }} · {{ s.message?.split('\n')[0] }}</summary>
        <pre v-if="s.verdict==='CE'">{{ s.message }}</pre><pre>{{ s.source }}</pre>
        <el-button @click="drafts[problem.id]=s.source">载入编辑器</el-button>
      </details>
    </template>
  </section>
</template>
<style scoped>
section { max-width: 980px; margin: auto; }
header { display:flex; gap:12px; align-items:center; flex-wrap:wrap; margin:16px 0; }
summary { overflow-wrap:anywhere; }
details { background:white; padding:12px; margin-bottom:6px; }
summary { cursor:pointer; }
pre,p { white-space:pre-wrap; overflow-wrap:anywhere; }
</style>
