import { api } from './http'

export interface AiConversationSummary {
  id: number
  title: string
  courseId: number | null
  assignmentId: number | null
  assignmentTitle: string | null
  updatedAt: string
}

export interface AiMessage {
  id: number
  role: 'user' | 'assistant'
  content: string
  createdAt: string
}

export interface AiConversationDetail {
  conversation: AiConversationSummary
  messages: AiMessage[]
}

export interface AiConversationPage {
  items: AiConversationSummary[]
  total: number
  page: number
  size: number
}

export interface AiConversationRequest {
  title?: string
  courseId?: number
  assignmentId?: number
}

const conversations = '/ai/conversations'

export function getAiConversations(page = 1, size = 10) {
  return api.get<AiConversationPage>(conversations, { page, size })
}

export function getAiConversation(id: number) {
  return api.get<AiConversationDetail>(`${conversations}/${id}`)
}

export function createAiConversation(request: AiConversationRequest = {}) {
  return api.post<AiConversationDetail>(conversations, request)
}

export function sendAiMessage(conversationId: number, content: string) {
  return api.post<AiConversationDetail>(`${conversations}/${conversationId}/messages`, { content })
}

export function analyzeAiAssignment(assignmentId: number) {
  return api.post<AiConversationDetail>(`${conversations}/assignment/${assignmentId}/analyze`)
}
