/**
 * 题型和题库管理 API（成员 C）。
 *
 * 作用：封装课程题型、题库、题目的增删改查和批量操作；类型与后端 DTO 对齐。
 */
import { api } from '@/api/http'

export type AnswerMode = 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'TRUE_FALSE' | 'FILL_BLANK' | 'SUBJECTIVE'
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'

export const answerModeLabels: Record<AnswerMode, string> = {
  SINGLE_CHOICE: '单选题',
  MULTIPLE_CHOICE: '多选题',
  TRUE_FALSE: '判断题',
  FILL_BLANK: '填空题',
  SUBJECTIVE: '简答题',
}

export const answerModeOptions: { value: AnswerMode; label: string }[] = [
  { value: 'SINGLE_CHOICE', label: '单选题（单选一个选项）' },
  { value: 'MULTIPLE_CHOICE', label: '多选题（可选多个选项）' },
  { value: 'TRUE_FALSE', label: '判断题（正确/错误）' },
  { value: 'FILL_BLANK', label: '填空题（填写文本）' },
  { value: 'SUBJECTIVE', label: '简答题（主观作答，教师批阅）' },
]

export const difficultyLabels: Record<Difficulty, string> = {
  EASY: '简单',
  MEDIUM: '中等',
  HARD: '困难',
}

export interface QuestionOption {
  key: string
  content: string
}

export interface QuestionTypeItem {
  id: number
  courseId?: number
  courseName: string
  name: string
  answerMode: AnswerMode
  description: string | null
  bankCount: number
  questionCount: number
  createdAt: string
  updatedAt: string
}

export interface QuestionTypePayload {
  courseId?: number
  courseName: string
  name: string
  answerMode: AnswerMode
  description?: string | null
}

export interface QuestionBankItem {
  id: number
  typeId: number
  typeName: string
  courseId?: number
  courseName: string
  answerMode: AnswerMode
  name: string
  description: string | null
  questionCount: number
  createdAt: string
  updatedAt: string
}

export interface QuestionBankPayload {
  name: string
  description?: string | null
}

export interface QuestionItem {
  knowledgeIds: number[]
  id: number
  bankId: number
  bankName: string
  typeId: number
  typeName: string
  courseId?: number
  courseName: string
  answerMode: AnswerMode
  stem: string
  options: QuestionOption[]
  answer: string
  analysis: string | null
  difficulty: Difficulty
  createdAt: string
  updatedAt: string
}

export interface QuestionPayload {
  bankId: number
  stem: string
  options?: QuestionOption[]
  answer: string
  analysis?: string | null
  difficulty: Difficulty
}

export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  size: number
}

export interface BatchResult {
  affected: number
}

export interface QuestionQuery {
  bankId?: number
  difficulty?: Difficulty | ''
  keyword?: string
  page?: number
  size?: number
}

export function listCourses() {
  return api.get<string[]>('/questions/courses')
}

export function listTypes(courseName?: string, keyword?: string) {
  return api.get<QuestionTypeItem[]>('/questions/types', {
    courseName: courseName?.trim() || undefined,
    keyword: keyword?.trim() || undefined,
  })
}

export function createType(payload: QuestionTypePayload) {
  return api.post<QuestionTypeItem>('/questions/types', payload)
}

export function updateType(typeId: number, payload: QuestionTypePayload) {
  return api.put<QuestionTypeItem>(`/questions/types/${typeId}`, payload)
}

export function deleteType(typeId: number) {
  return api.delete<null>(`/questions/types/${typeId}`)
}

export function listBanks(typeId: number) {
  return api.get<QuestionBankItem[]>(`/questions/types/${typeId}/banks`)
}

export function listBankOptions(courseName?: string) {
  return api.get<QuestionBankItem[]>('/questions/banks/options', {
    courseName: courseName?.trim() || undefined,
  })
}

export function createBank(typeId: number, payload: QuestionBankPayload) {
  return api.post<QuestionBankItem>(`/questions/types/${typeId}/banks`, payload)
}

export function updateBank(bankId: number, payload: QuestionBankPayload) {
  return api.put<QuestionBankItem>(`/questions/banks/${bankId}`, payload)
}

export function deleteBank(bankId: number) {
  return api.delete<null>(`/questions/banks/${bankId}`)
}

export function listQuestions(query: QuestionQuery = {}) {
  return api.get<PageResult<QuestionItem>>('/questions', {
    bankId: query.bankId,
    difficulty: query.difficulty || undefined,
    keyword: query.keyword?.trim() || undefined,
    page: query.page ?? 1,
    size: query.size ?? 10,
  })
}

export function getQuestion(questionId: number) {
  return api.get<QuestionItem>(`/questions/${questionId}`)
}

export function createQuestion(payload: QuestionPayload) {
  return api.post<QuestionItem>('/questions', payload)
}

export function updateQuestion(questionId: number, payload: QuestionPayload) {
  return api.put<QuestionItem>(`/questions/${questionId}`, payload)
}

export function deleteQuestion(questionId: number) {
  return api.delete<null>(`/questions/${questionId}`)
}

export function batchDeleteQuestions(ids: number[]) {
  return api.post<BatchResult>('/questions/batch/delete', { ids })
}

export function batchMoveQuestions(ids: number[], targetBankId: number) {
  return api.post<BatchResult>('/questions/batch/move', { ids, targetBankId })
}

export function batchDifficultyQuestions(ids: number[], difficulty: Difficulty) {
  return api.post<BatchResult>('/questions/batch/difficulty', { ids, difficulty })
}
