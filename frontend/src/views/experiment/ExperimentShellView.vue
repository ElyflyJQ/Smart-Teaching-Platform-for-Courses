<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { api, getErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import ModuleShell from '@/components/ModuleShell.vue'
import KnowledgeSelector, { type Chapter } from '@/components/knowledge/KnowledgeSelector.vue'
import KnowledgeTags from '@/components/knowledge/KnowledgeTags.vue'

import PracticeView from './PracticeView.vue'
import { ElMessageBox } from 'element-plus'
import CoursePicker from '@/components/knowledge/CoursePicker.vue'
const courseId = ref<number>()
import { getCourseDetail, type CourseClass } from '@/api/course'
const classes = ref<CourseClass[]>([])
async function publish(id:number, group:CourseClass) {
  try {
    await ElMessageBox.confirm('将实验分配给 ' + group.name + ' 当前全部学生？','按班发布')
    const count = await api.post<number>('/practice/'+id+'/classes/'+group.id)
    ElMessage.success('新增分配 ' + count + ' 人')
    await load()
  } catch(e) { if(e!=='cancel' && e!=='close') ElMessage.error(getErrorMessage(e)) }
}
const student = useAuthStore().role === 'STUDENT'
async function assign(id: number) {
  try {
    const { value } = await ElMessageBox.prompt('输入接收实验的学生学号，学生将看到实验标题和要求。','分配实验',{inputPattern:/^[A-Za-z0-9]{4,32}$/,inputErrorMessage:'请检查学号'})
    await api.post('/practice/' + id + '/assign', { studentNo: value })
    ElMessage.success('已分配给 ' + value)
    await load()
  } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(getErrorMessage(e)) }
}
interface Grade { number:string; name:string; attempts:number; passed:boolean; latest:string; time:string; source:string }
const grades = ref<Grade[]>([])
const report = ref('')
async function showGrades(id:number, title:string) {
  try {
    grades.value = await api.get<Grade[]>('/practice/' + id + '/grades')
    report.value = title
  } catch (e) { ElMessage.error(getErrorMessage(e)) }
}
const teacher = useAuthStore().role === 'TEACHER'
const chapters = ref<Chapter[]>([])
const blank = () => ({ title: '', requirements: '', ids: [] as number[], cases: [{ stdin: '', expected: '' }] })
const draft = ref(blank())
const items = ref<(ReturnType<typeof blank> & { id: number; published:boolean })[]>([])
const editing = ref<number>()
const published = ref(false)
function showForm(item?: typeof items.value[number]) {
  editing.value = item?.id
  published.value = !!item?.published
  draft.value = item ? { title:item.title,requirements:item.requirements,ids:[...item.ids],cases:item.cases.map(c=>({...c})) } : blank()
  open.value = true
}
async function removeDraft(id:number) {
  try {
    await ElMessageBox.confirm('确定删除这份未发布的实验草稿及用例？','删除草稿')
    await api.delete('/experiments/'+id+'?courseId='+courseId.value)
    await load()
  } catch(e) { if(e!=='cancel' && e!=='close') ElMessage.error(getErrorMessage(e)) }
}
const open = ref(false)
const busy = ref(false)
async function load() {
  try {
    const id = courseId.value
    if (!id) return
    const [tree, rows, course] = await Promise.all([
      api.get<Chapter[]>('/knowledge',{courseId:id}),
      api.get<typeof items.value>('/experiments',{courseId:id}), getCourseDetail(id)
    ])
    if (id !== courseId.value) return
    chapters.value = tree
    items.value = rows
    classes.value = course.classes
  } catch (e) { ElMessage.error(getErrorMessage(e)) }
}
watch(courseId, () => {
  draft.value = blank()
  items.value = []
  chapters.value = []
  classes.value = []
  open.value = false
  load()
})
async function save() {
  if (busy.value) return
  busy.value = true
  try {
    const body={...draft.value,courseId:courseId.value}
    if(editing.value) await api.put('/experiments/'+editing.value,body)
    else await api.post('/experiments',body)
    draft.value = blank()
    open.value = false
    ElMessage.success('实验已保存')
    await load()
  } catch (e) { ElMessage.error(getErrorMessage(e)) }
  finally { busy.value = false }
}
</script>

<template>
  <PracticeView v-if="student" />
  <ModuleShell v-else-if="!teacher" module-key="experiment" />
  <section v-else>
    <el-dialog :model-value="!!report" @close="report=''" :title="report + ' · 实验成绩'" width="min(860px,94vw)">
      <p>已分配 {{ grades.length }} 人　已提交 {{ grades.filter(g=>g.attempts).length }} 人　曾通过 {{ grades.filter(g=>g.passed).length }} 人</p>
      <el-table :data="grades" empty-text="尚未分配学生">
        <el-table-column type="expand"><template #default="{row}"><pre>{{ row.source || '暂无提交' }}</pre></template></el-table-column>
        <el-table-column prop="number" label="学号" min-width="130" />
        <el-table-column prop="name" label="姓名" />
        <el-table-column prop="attempts" label="次数" />
        <el-table-column label="曾通过"><template #default="{row}">{{ row.passed ? '是' : '否' }}</template></el-table-column>
        <el-table-column prop="latest" label="最近结果" min-width="105" />
        <el-table-column prop="time" label="提交时间" min-width="168" />
      </el-table>
    </el-dialog>
    <header><h2>实验管理</h2><el-button type="primary" :disabled="!courseId" @click="showForm()">创建实验</el-button></header>
    <CoursePicker v-model="courseId" />
    <p>可按关联班级或本课程学生学号分配。测试用例仅教师可见。</p>
    <el-empty v-if="!items.length" description="还没有实验，先创建一份草稿" />
    <el-card v-for="item in items" :key="item.id" shadow="never">
      <header><h3>{{ item.title }}</h3>
        <el-button @click="showForm(item)">{{ item.published?'调整知识点':'编辑草稿' }}</el-button>
        <el-button v-if="!item.published" type="danger" link @click="removeDraft(item.id)">删除草稿</el-button><el-button @click="showGrades(item.id,item.title)">查看成绩</el-button><el-button @click="assign(item.id)">分配给学生</el-button></header>
      <el-button v-for="group in classes" :key="group.id" size="small" @click="publish(item.id,group)">发布至 {{ group.name }}</el-button>
      <KnowledgeTags :chapters="chapters" :ids="item.ids" />
      <p>{{ item.requirements }}</p>
      <details>
        <summary>查看测试用例（{{ item.cases.length }}）</summary>
        <article v-for="(sample,i) in item.cases" :key="i">
          <div>输入 {{ i+1 }}<pre>{{ sample.stdin }}</pre></div>
          <div>预期输出<pre>{{ sample.expected }}</pre></div>
        </article>
      </details>
    </el-card>
    <el-dialog v-model="open" :title="published?'调整知识点':editing?'编辑草稿':'创建实验'" width="min(660px,94vw)">
      <el-form label-position="top">
        <el-form-item v-if="!published" label="实验名称"><el-input v-model="draft.title" maxlength="100" /></el-form-item>
        <el-form-item v-if="!published" label="实验要求"><el-input v-model="draft.requirements" type="textarea" :rows="4" maxlength="8000" /></el-form-item>
        <el-form-item label="关联知识点"><KnowledgeSelector v-model="draft.ids" :chapters="chapters" /></el-form-item>
        <template v-if="!published"><div v-for="(sample,i) in draft.cases" :key="i">
          <header>用例 {{ i+1 }}<el-button link :disabled="draft.cases.length===1" @click="draft.cases.splice(i,1)">移除</el-button></header>
          <article>
            <el-input v-model="sample.stdin" type="textarea" placeholder="标准输入" maxlength="8000" />
            <el-input v-model="sample.expected" type="textarea" placeholder="预期输出" maxlength="8000" />
          </article>
        </div>
        <el-button :disabled="draft.cases.length>=20" @click="draft.cases.push({stdin:'',expected:''})">添加用例</el-button></template>
      </el-form>
      <template #footer>
        <el-button @click="open=false">关闭</el-button>
        <el-button type="primary" :loading="busy" :disabled="!draft.title.trim() || !draft.requirements.trim()" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
section { max-width: 980px; margin: auto; overflow-wrap: anywhere; }
header, article { display: flex; flex-wrap:wrap; justify-content: space-between; align-items: center; gap: 14px; }
article { margin: 12px 0; align-items: start; }
article div { flex: 1; min-width: 0; }
.el-card { margin: 14px 0; }
p, pre { white-space: pre-wrap; color: #526780; }
pre { background: #f4f7fa; padding: 12px; }
summary { cursor: pointer; color: #2263ad; }
</style>
