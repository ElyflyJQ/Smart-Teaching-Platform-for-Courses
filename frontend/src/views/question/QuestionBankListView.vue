<!--
  作用：题型下的题库列表页（成员 C，教师可用）。列出某个题型下的题库，弹窗新建和编辑题库，进入题库查看题目。
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ElButton, ElDialog, ElInput, ElMessage, ElMessageBox, ElTag } from 'element-plus'
import {
  answerModeLabels,
  createBank,
  deleteBank,
  listBanks,
  listTypes,
  updateBank,
  type QuestionBankItem,
  type QuestionTypeItem,
} from '@/api/question'
import { getErrorMessage } from '@/api/http'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const typeId = computed(() => Number(route.params.typeId))
const typeInfo = ref<QuestionTypeItem | null>(null)
const banks = ref<QuestionBankItem[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ name: '', description: '' })

async function loadType() {
  try {
    const types = await listTypes()
    typeInfo.value = types.find((item) => item.id === typeId.value) ?? null
  } catch {
    // 题型信息加载失败时页面仍可展示题库列表。
  }
}

async function loadBanks() {
  loading.value = true
  try {
    banks.value = await listBanks(typeId.value)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.name = ''
  form.description = ''
  dialogVisible.value = true
}

function openEdit(item: QuestionBankItem) {
  editingId.value = item.id
  form.name = item.name
  form.description = item.description ?? ''
  dialogVisible.value = true
}

async function submitForm() {
  const name = form.name.trim()
  if (!name) {
    ElMessage.warning('请输入题库名称')
    return
  }
  saving.value = true
  try {
    const payload = { name, description: form.description.trim() || null }
    if (editingId.value) {
      await updateBank(editingId.value, payload)
      ElMessage.success('题库已更新')
    } else {
      await createBank(typeId.value, payload)
      ElMessage.success('题库创建成功')
    }
    dialogVisible.value = false
    await Promise.all([loadBanks(), loadType()])
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    saving.value = false
  }
}

async function removeBank(item: QuestionBankItem) {
  try {
    await ElMessageBox.confirm(`确定删除题库“${item.name}”吗？题库下还有题目时不能删除。`, '删除题库', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await deleteBank(item.id)
    ElMessage.success('题库已删除')
    await Promise.all([loadBanks(), loadType()])
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error))
  }
}

async function refresh() {
  if (!Number.isFinite(typeId.value)) return
  await Promise.all([loadType(), loadBanks()])
}

onMounted(refresh)
watch(typeId, refresh)
</script>

<template>
  <section class="bank-page">
    <header class="page-head">
      <div>
        <p class="kicker">MEMBER C / QUESTION BANK</p>
        <h2>{{ typeInfo?.name || '题库列表' }}</h2>
        <p class="lead">
          课程：{{ typeInfo?.courseName || '—' }}
          <ElTag v-if="typeInfo" size="small" effect="plain" style="margin-left: 8px">{{ answerModeLabels[typeInfo.answerMode] }}</ElTag>
          <span v-if="typeInfo?.description"> · {{ typeInfo.description }}</span>
        </p>
        <p class="back"><RouterLink to="/modules/question">← 返回题型列表</RouterLink></p>
      </div>
      <ElButton type="primary" size="large" @click="openCreate">＋ 新建题库</ElButton>
    </header>

    <div v-loading="loading" class="table-card">
      <table v-if="banks.length">
        <thead>
          <tr>
            <th>题库名称</th>
            <th>说明</th>
            <th>题目数</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in banks" :key="item.id">
            <td><strong>{{ item.name }}</strong></td>
            <td class="desc">{{ item.description || '—' }}</td>
            <td><span class="count-pill">{{ item.questionCount }}</span></td>
            <td>{{ formatDateTime(item.updatedAt) }}</td>
            <td class="actions">
              <RouterLink class="detail-link" :to="{ name: 'question-list', params: { bankId: item.id } }">查看题目 →</RouterLink>
              <button type="button" class="link-button" @click="openEdit(item)">编辑</button>
              <button type="button" class="link-button danger" @click="removeBank(item)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else-if="!loading" class="empty">
        <div class="empty-mark">库</div>
        <h3>这个题型下还没有题库</h3>
        <p>新建题库后就可以往里面录入题目，比如按章节或难度分别建库。</p>
        <ElButton type="primary" @click="openCreate">新建第一个题库</ElButton>
      </div>
    </div>

    <ElDialog v-model="dialogVisible" :title="editingId ? '编辑题库' : '新建题库'" width="520px" destroy-on-close>
      <form class="form" @submit.prevent="submitForm">
        <label class="field">
          <span>题库名称 <i>*</i></span>
          <ElInput v-model="form.name" maxlength="80" placeholder="例如 第一章基础题、期末复习题库" />
        </label>
        <label class="field">
          <span>说明</span>
          <ElInput v-model="form.description" type="textarea" :rows="2" maxlength="255" show-word-limit placeholder="可选，说明该题库的用途" />
        </label>
      </form>
      <template #footer>
        <ElButton @click="dialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="saving" @click="submitForm">{{ editingId ? '保存修改' : '创建题库' }}</ElButton>
      </template>
    </ElDialog>
  </section>
</template>

<style scoped>
.bank-page { display: flex; flex-direction: column; gap: 20px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.kicker { margin: 0 0 6px; font-size: 10px; font-weight: 700; letter-spacing: .14em; color: #2e869f; }
h2 { margin: 0; font-size: clamp(25px, 3.3vw, 35px); line-height: 1.3; color: var(--navy); }
.lead { max-width: 720px; margin: 8px 0 0; color: var(--muted); }
.back { margin: 10px 0 0; font-size: 12px; }
.back a { color: #177b96; font-weight: 700; }
.table-card { min-height: 160px; padding: 6px 18px; overflow-x: auto; background: rgba(255,255,255,.92); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 28px rgba(31,66,92,.04); }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th { padding: 11px 10px; font-size: 11px; font-weight: 700; color: #718491; text-align: left; background: #f3f8fb; }
td { padding: 13px 10px; color: #3d566a; border-bottom: 1px solid #eaf0f4; vertical-align: middle; }
tbody tr:last-child td { border-bottom: 0; }
td strong { color: var(--navy); }
td.desc { max-width: 280px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.count-pill { padding: 2px 9px; font-size: 11px; font-weight: 700; color: #1a7188; background: #e8f5f8; border-radius: 999px; }
.actions { white-space: nowrap; }
.detail-link { font-size: 12px; font-weight: 700; color: #177b96; }
.link-button { padding: 3px 6px; margin-left: 6px; font-size: 12px; color: #365d77; cursor: pointer; background: transparent; border: 0; border-radius: 6px; }
.link-button:hover { background: #e6f0f7; }
.link-button.danger { color: #b45345; }
.link-button.danger:hover { background: #fbeae7; }
.empty { display: grid; padding: 46px 20px; text-align: center; place-items: center; }
.empty-mark { display: grid; width: 54px; height: 54px; margin-bottom: 11px; font-size: 21px; font-weight: 800; color: #2b849a; place-items: center; background: #e6f4f8; border-radius: 16px 5px 16px 5px; }
.empty h3 { margin: 0; color: var(--navy); }
.empty p { margin: 6px 0 16px; font-size: 13px; color: var(--muted); }
.field { display: block; margin-bottom: 16px; }
.field > span { display: block; margin-bottom: 7px; font-size: 12px; font-weight: 700; color: #3b5264; }
.field i { font-style: normal; color: #c25c4a; }
@media (max-width: 800px) { .page-head { flex-direction: column; } }
</style>
