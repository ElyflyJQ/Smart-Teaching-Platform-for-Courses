<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import ModuleShell from '@/components/ModuleShell.vue'
import KnowledgeSelector, { type Chapter } from '@/components/knowledge/KnowledgeSelector.vue'
import KnowledgeTags from '@/components/knowledge/KnowledgeTags.vue'
import { ElMessageBox } from 'element-plus'

import { api, getErrorMessage } from '@/api/http'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

import CoursePicker from '@/components/knowledge/CoursePicker.vue'
const courseId = ref<number>()
const preview = import.meta.env.DEV && location.pathname === '/d-preview.html'
const dev = preview || useAuthStore().role === 'TEACHER'
const student = !preview && useAuthStore().role === 'STUDENT'
const mapMode = ref(student)
async function reload() {
  const id = courseId.value
  if (!id) return
  const result = await api.get<Chapter[]>('/knowledge', {courseId:id})
  if (courseId.value === id) chapters.value = result
}
async function persist(action: () => Promise<unknown>) {
  try {
    await action()
    open.value = false
    await reload()
  } catch (e) { ElMessage.error(getErrorMessage(e)) }
}
const key = 'd.knowledge.preview.v1'
const chapters = ref<Chapter[]>(!preview ? [] : JSON.parse(localStorage.getItem(key) || 'null') ?? [
  { id: 1, name: '程序基础', points: [{ id: 11, name: '输入输出', description: '读取两个整数并输出它们的和。' }] },
  { id: 2, name: '流程控制', points: [{ id: 21, name: '循环', description: '使用 for 循环计算累加和。' }] },
])
watch(courseId, () => {
  chapters.value = []
  query.value = ''
  open.value = false
  reload().catch(e => ElMessage.error(getErrorMessage(e)))
})
if (preview) watch(chapters, value => localStorage.setItem(key, JSON.stringify(value)), { deep: true })
const query = ref('')
const ids = ref<number[]>([])
const visible = computed(() => {
  const q = query.value.trim().toLowerCase()
  return chapters.value.map(c => ({
    ...c, points: c.name.toLowerCase().includes(q) ? c.points :
      c.points.filter(p => (p.name + ' ' + p.description).toLowerCase().includes(q))
  })).filter(c => c.points.length || c.name.toLowerCase().includes(q))
})
type Point = Chapter['points'][number]
const draft = ref({ chapter: 0, id: 0, name: '', description: '' })
const open = ref(false)
function edit(chapter = 0, item?: Chapter | Point) {
  draft.value = { chapter, id: item?.id ?? 0, name: item?.name ?? '',
    description: item && 'description' in item ? item.description : '' }
  open.value = true
}
function save() {
  const { chapter, id, name, description } = draft.value
  if (!name.trim()) return
  if (!preview) {
    const kind = chapter ? 'points' : 'chapters'
    const path = chapter ? '/knowledge/chapters/' + chapter + '/points' : '/knowledge/chapters?courseId=' + courseId.value
    return persist(() => id ? api.put('/knowledge/' + kind + '/' + id, { name, description })
      : api.post(path, { name, description }))
  }
  if (chapter) {
    const points = chapters.value.find(c => c.id === chapter)!.points
    const point = { id: id || Date.now(), name: name.trim(), description }
    if (id) Object.assign(points.find(p => p.id === id)!, point)
    else points.push(point)
  } else if (id) chapters.value.find(c => c.id === id)!.name = name.trim()
  else chapters.value.push({ id: Date.now(), name: name.trim(), points: [] })
  open.value = false
}
async function remove(chapter: number, point?: number) {
  if (!await ElMessageBox.confirm(point ? '删除此知识点及其关联？' : '删除章节及其全部知识点？').then(() => true, () => false)) return
  if (!preview) return persist(() => api.delete('/knowledge/' + (point ? 'points/' + point : 'chapters/' + chapter)))
  const c = chapters.value.find(x => x.id === chapter)!
  if (point) c.points = c.points.filter(p => p.id !== point)
  else chapters.value = chapters.value.filter(x => x.id !== chapter)
  ids.value = ids.value.filter(id => chapters.value.some(x => x.points.some(p => p.id === id)))
}
</script>

<template>
  <ModuleShell v-if="!dev && !student" module-key="knowledge" />
  <section v-else>
    <h2>课程知识图谱</h2>
    <el-alert v-if="preview" title="开发预览 · 示例数据仅保存在当前浏览器，不会写入课程数据库" :closable="false" />
    <CoursePicker v-else v-model="courseId" />
    <header>
      <el-input v-model="query" clearable placeholder="搜索章节、知识点或说明" />
      <el-button @click="mapMode=!mapMode">{{ mapMode ? '列表视图' : '图谱视图' }}</el-button>
      <el-button v-if="dev && (preview || courseId)" type="primary" @click="edit()">新增章节</el-button>
    </header>
    <el-empty v-if="!visible.length" description="没有匹配的章节或知识点" />
    <div v-if="mapMode && visible.length" class="tree">
      <strong>课程知识 · {{ visible.length }} 章</strong>
      <section v-for="c in visible" :key="c.id">
        <b>{{ c.name }}</b>
        <details v-for="p in c.points" :key="p.id"><summary>{{ p.name }}</summary><p>{{ p.description || '暂无说明' }}</p></details>
      </section>
    </div>
    <template v-if="!mapMode">
    <el-card v-for="c in visible" :key="c.id" shadow="never">
      <header>
        <strong>{{ c.name }}</strong>
        <el-button v-if="dev" link type="primary" @click="edit(c.id)">新增知识点</el-button>
        <el-button v-if="dev" link @click="edit(0,c)">编辑章节</el-button>
        <el-button v-if="dev" link type="danger" @click="remove(c.id)">删除章节</el-button>
      </header>
      <article v-for="p in c.points" :key="p.id">
        <div><b>{{ p.name }}</b><p>{{ p.description }}</p></div>
        <el-button v-if="dev" link @click="edit(c.id,p)">编辑</el-button>
        <el-button v-if="dev" link type="danger" @click="remove(c.id,p.id)">删除</el-button>
      </article>
    </el-card>
    </template>
    <el-card v-if="preview" shadow="never">
      <h3>关联组件预览</h3>
      <KnowledgeSelector v-model="ids" :chapters="chapters" />
      <KnowledgeTags :ids="ids" :chapters="chapters" />
    </el-card>
    <el-dialog v-model="open" :title="draft.chapter ? '知识点' : '章节'" width="min(460px,90vw)">
      <el-input v-model="draft.name" placeholder="名称" maxlength="80" />
      <el-input v-if="draft.chapter" v-model="draft.description" type="textarea" placeholder="知识点说明" :rows="4" />
      <template #footer>
        <el-button @click="open=false">取消</el-button>
        <el-button type="primary" :disabled="!draft.name.trim()" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.tree { background:white; padding:24px; border-radius:16px; overflow-wrap:anywhere }
.tree strong { display:inline-block; background:#164a67; color:white; padding:10px 20px; border-radius:20px }
.tree section { margin:0 0 0 26px; padding:20px 0 4px 28px; border-left:2px solid #8bc8ca }
.tree b { color:#12685f; background:#def5ed; padding:6px 14px; border-radius:10px }
.tree details { margin:14px 0 0 20px; border-left:2px solid #aad9c9; background:#f4f8fa; padding:10px 18px }
summary { cursor:pointer }
section { max-width: 980px; margin: auto; }
header, article { display: flex; align-items: center; gap: 10px; margin: 12px 0; flex-wrap: wrap; }
strong, article div, header .el-input { flex: 1; overflow-wrap: anywhere; }
article { border-top: 1px solid #e5ebf2; padding: 15px 0 0 18px; }
p { white-space: pre-wrap; color: #526780; margin: 6px 0; }
.el-card, .el-textarea, .el-space { margin-top: 14px; }
</style>
