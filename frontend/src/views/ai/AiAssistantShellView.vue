<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  analyzeAiAssignment, createAiConversation, getAiConversation, getAiConversations, sendAiMessage,
  type AiConversationDetail, type AiConversationSummary,
} from '@/api/ai'
import { getErrorMessage } from '@/api/http'

const route = useRoute()
const router = useRouter()
const pageSize = 10
const page = ref(1)
const total = ref(0)
const conversations = ref<AiConversationSummary[]>([])
const listLoading = ref(false)
const listError = ref('')
const detailLoading = ref(false)
const detailError = ref('')
const activeId = ref<number | null>(null)
const detail = ref<AiConversationDetail | null>(null)
const question = ref('')
const actionError = ref('')
const action = ref<'create' | 'analyze' | 'send' | null>(null)
const locked = computed(() => action.value !== null || detailLoading.value)

const assignmentId = computed(() => {
  const value = route.query.assignmentId
  if (typeof value !== 'string' || !/^[1-9]\d*$/.test(value)) return null
  const id = Number(value)
  return Number.isSafeInteger(id) ? id : null
})
const invalidAssignmentLink = computed(() => route.query.assignmentId !== undefined && assignmentId.value === null)

async function loadList(targetPage = page.value) {
  listLoading.value = true
  listError.value = ''
  try {
    const data = await getAiConversations(targetPage, pageSize)
    conversations.value = data.items
    total.value = data.total
    page.value = data.page
  } catch (failure) {
    listError.value = getErrorMessage(failure)
  } finally {
    listLoading.value = false
  }
}

async function clearAssignmentLink() {
  if (route.query.assignmentId !== undefined) {
    await router.replace({ name: 'ai-shell' })
  }
}

async function openConversation(id: number, keepDraft = false) {
  if (locked.value) return
  detailLoading.value = true
  detailError.value = ''
  actionError.value = ''
  if (!keepDraft) question.value = ''
  activeId.value = id
  detail.value = null
  try {
    await clearAssignmentLink()
    detail.value = await getAiConversation(id)
  } catch (failure) {
    detailError.value = getErrorMessage(failure)
  } finally {
    detailLoading.value = false
  }
}

async function startConversation(kind: 'create' | 'analyze') {
  if (locked.value || listLoading.value) return
  const assignment = assignmentId.value
  if (kind === 'analyze' && assignment === null) return
  action.value = kind
  actionError.value = ''
  try {
    const opened = kind === 'analyze' && assignment !== null
      ? await analyzeAiAssignment(assignment)
      : await createAiConversation()
    detail.value = opened
    activeId.value = opened.conversation.id
    question.value = ''
    detailError.value = ''
    await clearAssignmentLink()
    await loadList(1)
  } catch (failure) {
    actionError.value = getErrorMessage(failure)
  } finally {
    action.value = null
  }
}

async function send() {
  if (locked.value || !detail.value) return
  const text = question.value.trim()
  if (!text || text.length > 2000) {
    actionError.value = '请输入 1–2000 个字符的学习问题'
    return
  }
  action.value = 'send'
  actionError.value = ''
  try {
    detail.value = await sendAiMessage(detail.value.conversation.id, text)
    question.value = ''
    if (!listLoading.value) await loadList(1)
  } catch (failure) {
    // 失败保留问题，等待学生决定是否重试。
    actionError.value = getErrorMessage(failure)
  } finally {
    action.value = null
  }
}

function readableTime(iso: string) {
  return iso.replace('T', ' ').slice(0, 19)
}

onMounted(() => loadList())
</script>

<template>
  <section class="ai-page" aria-labelledby="ai-heading">
    <header>
      <h2 id="ai-heading">课程 AI 助教</h2>
      <p class="muted">用于课程学习和作业思路梳理。生成内容仅供参考，请勿输入个人敏感信息。</p>
    </header>
    <div class="ai-layout">
      <aside class="panel sidebar" aria-label="我的助教会话">
        <div class="toolbar">
          <h3>我的会话</h3>
          <ElButton type="primary" :loading="action === 'create'" :disabled="locked || listLoading"
            @click="startConversation('create')">新建会话</ElButton>
        </div>
        <p v-if="listLoading" role="status">正在加载会话列表…</p>
        <template v-else-if="listError">
          <ElAlert :title="listError" type="error" :closable="false" show-icon />
          <ElButton :disabled="locked" @click="loadList()">重试</ElButton>
        </template>
        <p v-else-if="!conversations.length" class="muted">暂无会话。</p>
        <template v-else>
          <ul class="conversation-list">
            <li v-for="item in conversations" :key="item.id">
              <button type="button" class="conversation" :aria-pressed="item.id === activeId"
                :disabled="locked" @click="openConversation(item.id)">
                <strong>{{ item.title }}</strong>
                <span v-if="item.assignmentTitle" class="muted">作业：{{ item.assignmentTitle }}</span>
                <time class="muted">{{ readableTime(item.updatedAt) }}</time>
              </button>
            </li>
          </ul>
          <ElPagination v-if="total > pageSize" layout="prev, pager, next" small
            :current-page="page" :page-size="pageSize" :total="total" :disabled="locked || listLoading"
            @current-change="loadList" />
        </template>
      </aside>

      <section class="panel dialog-panel" aria-label="助教对话" :aria-busy="locked">
        <ElAlert v-if="invalidAssignmentLink" title="作业链接无效，请从作业详情重新进入。"
          type="warning" :closable="false" show-icon />
        <div v-if="assignmentId !== null" class="assignment-entry">
          <h3>作业解析</h3>
          <p>确认后，助教会使用作业标题和要求，给出解题提示与自查建议。</p>
          <div class="toolbar">
            <ElButton type="primary" :loading="action === 'analyze'" :disabled="locked || listLoading"
              @click="startConversation('analyze')">生成作业解析</ElButton>
            <RouterLink :to="{ name: 'assignment-shell', query: { assignmentId } }">返回作业详情</RouterLink>
          </div>
        </div>
        <ElAlert v-if="actionError" :title="actionError" type="error" :closable="false" show-icon />
        <p v-if="detailLoading" role="status">正在加载消息…</p>
        <template v-else-if="detailError">
          <ElAlert :title="detailError" type="error" :closable="false" show-icon />
          <div v-if="activeId !== null"><ElButton @click="openConversation(activeId)">重试</ElButton></div>
        </template>
        <template v-else-if="detail">
          <div class="toolbar">
            <h3>{{ detail.conversation.title }}</h3>
            <ElButton :disabled="locked" @click="openConversation(detail.conversation.id, true)">刷新会话</ElButton>
          </div>
          <p v-if="detail.conversation.assignmentTitle" class="muted">关联作业：{{ detail.conversation.assignmentTitle }}</p>
          <p v-if="!detail.messages.length" class="muted">暂无消息，可以输入具体的学习问题。</p>
          <ol v-else class="message-list" aria-label="会话消息">
            <li v-for="message in detail.messages" :key="message.id" class="message" :class="message.role">
              <div class="message-meta">
                <strong>{{ message.role === 'user' ? '我' : '课程助教' }}</strong>
                <time class="muted">{{ readableTime(message.createdAt) }}</time>
              </div>
              <p>{{ message.content }}</p>
            </li>
          </ol>
          <form class="composer" aria-label="发送学习问题" @submit.prevent="send">
            <label for="ai-question">学习问题</label>
            <ElInput id="ai-question" v-model="question" type="textarea" :rows="4"
              :maxlength="2000" :disabled="locked" show-word-limit />
            <div><ElButton type="primary" native-type="submit" :loading="action === 'send'"
              :disabled="locked || !question.trim()">发送</ElButton></div>
          </form>
        </template>
        <p v-else-if="assignmentId === null && !actionError" class="muted">新建或选择一个会话开始课程学习问答。</p>
        <p v-if="action === 'analyze' || action === 'send'" role="status">助教正在生成回复…</p>
      </section>
    </div>
  </section>
</template>

<style scoped>
.ai-page, .sidebar, .dialog-panel, .composer { display: grid; gap: 14px; align-content: start; min-width: 0; }
.ai-page h2, .ai-page h3, .ai-page p { margin: 0; }
.ai-page header { display: grid; gap: 6px; }
.ai-layout { display: grid; grid-template-columns: minmax(230px, 1fr) minmax(0, 2.6fr); gap: 16px; }
.panel { background: #fff; border: 1px solid var(--line); border-radius: 12px; padding: 16px; }
.toolbar, .message-meta { display: flex; align-items: center; flex-wrap: wrap; justify-content: space-between; gap: 8px; }
.muted { color: var(--muted); font-size: .9rem; }
.conversation-list, .message-list { display: grid; gap: 8px; padding: 0; margin: 0; list-style: none; }
.conversation, .message, .assignment-entry { padding: 12px; border-radius: 8px; border: 1px solid var(--line); }
.conversation { display: grid; gap: 4px; width: 100%; font: inherit; text-align: left; color: inherit; background: #fff; cursor: pointer; }
.conversation[aria-pressed="true"], .message.user { background: var(--el-color-primary-light-9); }
.conversation:disabled { cursor: default; }
.conversation strong, .conversation span, .dialog-panel h3, .message p { overflow-wrap: anywhere; }
.message p { white-space: pre-wrap; margin-top: 6px; line-height: 1.65; }
.assignment-entry { display: grid; gap: 8px; }
@media (max-width: 800px) { .ai-layout { grid-template-columns: minmax(0, 1fr); } }
</style>

