<!--
  作用：班级与学生管理列表页（成员 A，教师/管理员可用）。
  调用真实 /api/classes 查询按年级、专业分组展示；通过弹窗创建班级并关联班主任教师。
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ElButton, ElDialog, ElInput, ElMessage, ElOption, ElSelect } from 'element-plus'
import { createClass, listClasses, type ClassListItem } from '@/api/schoolclass'
import { listTeachers, type TeacherOption } from '@/api/user'
import { getErrorMessage } from '@/api/http'
import { formatDate } from '@/utils/format'

interface MajorGroup { major: string; items: ClassListItem[] }
interface GradeGroup { grade: string; majors: MajorGroup[] }

const router = useRouter()
const classes = ref<ClassListItem[]>([])
const teachers = ref<TeacherOption[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const creating = ref(false)
const filters = reactive({ grade: '', major: '', keyword: '' })
const createForm = reactive<{ grade: string; major: string; name: string; headTeacherId: number | undefined }>({
  grade: '',
  major: '',
  name: '',
  headTeacherId: undefined,
})

const groups = computed<GradeGroup[]>(() => {
  const result: GradeGroup[] = []
  for (const item of classes.value) {
    let grade = result.find((entry) => entry.grade === item.grade)
    if (!grade) {
      grade = { grade: item.grade, majors: [] }
      result.push(grade)
    }
    let major = grade.majors.find((entry) => entry.major === item.major)
    if (!major) {
      major = { major: item.major, items: [] }
      grade.majors.push(major)
    }
    major.items.push(item)
  }
  return result
})

const totalStudents = computed(() => classes.value.reduce((sum, item) => sum + item.studentCount, 0))

async function loadClasses() {
  loading.value = true
  try {
    classes.value = await listClasses({
      grade: filters.grade.trim() || undefined,
      major: filters.major.trim() || undefined,
      keyword: filters.keyword.trim() || undefined,
    })
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.grade = ''
  filters.major = ''
  filters.keyword = ''
  loadClasses()
}

async function openCreate() {
  createForm.grade = ''
  createForm.major = ''
  createForm.name = ''
  createForm.headTeacherId = undefined
  if (!teachers.value.length) {
    try {
      teachers.value = await listTeachers()
    } catch (error) {
      ElMessage.error(getErrorMessage(error))
      return
    }
  }
  dialogVisible.value = true
}

async function submitCreate() {
  if (!createForm.grade.trim() || !createForm.major.trim() || !createForm.name.trim()) {
    ElMessage.warning('请填写年级、专业和班级名称')
    return
  }
  if (!createForm.headTeacherId) {
    ElMessage.warning('请选择班主任教师')
    return
  }
  creating.value = true
  try {
    const created = await createClass({
      grade: createForm.grade.trim(),
      major: createForm.major.trim(),
      name: createForm.name.trim(),
      headTeacherId: createForm.headTeacherId,
    })
    ElMessage.success('班级创建成功')
    dialogVisible.value = false
    await router.push({ name: 'schoolclass-detail', params: { id: created.basic.id } })
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    creating.value = false
  }
}

onMounted(async () => {
  await loadClasses()
  try {
    teachers.value = await listTeachers()
  } catch {
    // 列表访问不受影响；打开创建弹窗时还会再次尝试加载教师选项并展示错误。
  }
})
</script>

<template>
  <section class="class-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER A / CLASS &amp; STUDENTS</p>
        <h2>班级与学生管理</h2>
        <p class="lead">按年级和专业查看班级，进入班级后可导入名单批量建号、按学号添加或移除学生。</p>
      </div>
      <ElButton type="primary" size="large" @click="openCreate">＋ 创建班级</ElButton>
    </header>

    <div class="summary-row">
      <div class="summary"><strong>{{ classes.length }}</strong><span>当前班级</span></div>
      <div class="summary"><strong>{{ totalStudents }}</strong><span>学生成员关系</span></div>
      <div class="summary wide"><span>权限提示</span><p>教师可查看全部班级，只有管理员或该班班主任可维护学生名单。</p></div>
    </div>

    <form class="filters" @submit.prevent="loadClasses">
      <ElInput v-model="filters.grade" placeholder="年级，如 2024级" clearable />
      <ElInput v-model="filters.major" placeholder="专业" clearable />
      <ElInput v-model="filters.keyword" placeholder="搜索班级名称" clearable />
      <ElButton type="primary" native-type="submit" :loading="loading">查询</ElButton>
      <ElButton @click="resetFilters">重置</ElButton>
    </form>

    <div v-loading="loading" class="class-groups">
      <template v-if="groups.length">
        <section v-for="grade in groups" :key="grade.grade" class="grade-block">
          <div class="grade-title">
            <span class="grade-badge">{{ grade.grade }}</span>
            <span class="grade-count">{{ grade.majors.reduce((sum, major) => sum + major.items.length, 0) }} 个班级</span>
          </div>
          <div v-for="major in grade.majors" :key="major.major" class="major-block">
            <h3>{{ major.major }}</h3>
            <div class="table-wrap">
              <table>
                <thead><tr><th>班级名称</th><th>班主任</th><th>学生人数</th><th>成立时间</th><th>操作</th></tr></thead>
                <tbody>
                  <tr v-for="item in major.items" :key="item.id">
                    <td><strong>{{ item.name }}</strong></td>
                    <td>{{ item.headTeacherName }}</td>
                    <td><span class="count-pill">{{ item.studentCount }} 人</span></td>
                    <td>{{ formatDate(item.foundedAt) }}</td>
                    <td><RouterLink class="detail-link" :to="{ name: 'schoolclass-detail', params: { id: item.id } }">进入班级 →</RouterLink></td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </section>
      </template>
      <div v-else-if="!loading" class="empty">
        <div class="empty-mark">班</div>
        <h3>还没有符合条件的班级</h3>
        <p>教师注册完成后即可创建班级；班主任只能从启用中的教师账号中选择。</p>
        <ElButton type="primary" @click="openCreate">创建第一个班级</ElButton>
      </div>
    </div>

    <ElDialog v-model="dialogVisible" title="创建班级" width="560px" destroy-on-close>
      <form class="create-form" @submit.prevent="submitCreate">
        <div class="two-cols">
          <label class="field"><span>年级 <i>*</i></span><ElInput v-model="createForm.grade" size="large" maxlength="20" placeholder="例如 2024级" /></label>
          <label class="field"><span>专业 <i>*</i></span><ElInput v-model="createForm.major" size="large" maxlength="50" placeholder="例如 计算机科学与技术" /></label>
        </div>
        <label class="field"><span>班级名称 <i>*</i></span><ElInput v-model="createForm.name" size="large" maxlength="50" placeholder="例如 计科2401班" /></label>
        <label class="field">
          <span>班主任教师 <i>*</i></span>
          <ElSelect v-model="createForm.headTeacherId" size="large" placeholder="请选择启用中的教师账号" style="width: 100%">
            <ElOption v-for="teacher in teachers" :key="teacher.id" :label="`${teacher.realName}（${teacher.username}）`" :value="teacher.id" />
          </ElSelect>
          <small v-if="!teachers.length">暂无启用中的教师，请先让教师完成注册。</small>
        </label>
      </form>
      <template #footer>
        <ElButton @click="dialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="creating" @click="submitCreate">创建并进入班级</ElButton>
      </template>
    </ElDialog>
  </section>
</template>

<style scoped>
.class-page { display: flex; flex-direction: column; gap: 23px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 690px; margin: 8px 0 0; color: var(--muted); }
.summary-row { display: flex; gap: 13px; }
.summary { display: flex; gap: 11px; align-items: center; min-width: 145px; padding: 15px 19px; background: rgba(255,255,255,.9); border: 1px solid var(--line); border-radius: 12px; }
.summary strong { font-size: 27px; line-height: 1; color: var(--navy); }
.summary span { font-size: 12px; color: var(--muted); }
.summary.wide { flex: 1; align-items: flex-start; flex-direction: column; gap: 2px; }
.summary.wide p { margin: 0; font-size: 12px; line-height: 1.65; color: #445c70; }
.filters { display: grid; grid-template-columns: 1fr 1fr 1.2fr auto auto; gap: 10px; padding: 16px; background: #fff; border: 1px solid var(--line); border-radius: 12px; }
.class-groups { display: flex; flex-direction: column; gap: 21px; min-height: 180px; }
.grade-block { padding: 22px 24px 11px; background: rgba(255,255,255,.9); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
.grade-title { display: flex; gap: 12px; align-items: center; padding-bottom: 14px; border-bottom: 1px solid #e4edf3; }
.grade-badge { padding: 4px 13px; font-size: 14px; font-weight: 800; color: #fff; background: linear-gradient(135deg, #1c6d8a, #18435e); border-radius: 7px; }
.grade-count { font-size: 11px; color: var(--muted); }
.major-block { margin-top: 17px; }
.major-block h3 { margin: 0 0 9px; font-size: 13px; color: #2b667d; }
.table-wrap { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 9px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
td { padding: 13px 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; }
tbody tr:last-child td { border-bottom: 0; }
td strong { color: var(--navy); }
.count-pill { padding: 2px 8px; font-size: 11px; font-weight: 700; color: #1a7188; background: #e8f5f8; border-radius: 999px; }
.detail-link { font-size: 12px; font-weight: 700; color: #177b96; }
.empty { display: grid; padding: 50px 20px; text-align: center; place-items: center; background: rgba(255,255,255,.82); border: 1px dashed #c9dbe7; border-radius: 15px; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.empty h3 { margin: 0; color: var(--navy); }
.empty p { margin: 6px 0 16px; font-size: 13px; color: var(--muted); }
.field { display: block; margin-bottom: 18px; }
.field > span { display: block; margin-bottom: 7px; font-size: 12px; font-weight: 700; color: #3b5264; }
.field i { font-style: normal; color: #c25c4a; }
.field small { display: block; margin-top: 6px; font-size: 11px; color: #8a979f; }
.two-cols { display: grid; grid-template-columns: 1fr 1fr; gap: 15px; }
@media (max-width: 800px) { .page-head { flex-direction: column; } .summary-row { flex-wrap: wrap; } .filters { grid-template-columns: 1fr 1fr; } .filters :deep(.el-input:nth-child(3)) { grid-column: 1 / -1; } }
@media (max-width: 520px) { .two-cols { grid-template-columns: 1fr; } .filters { grid-template-columns: 1fr; } .filters :deep(.el-input:nth-child(3)) { grid-column: auto; } }
</style>

