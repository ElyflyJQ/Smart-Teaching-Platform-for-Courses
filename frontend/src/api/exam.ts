/**
 * 考试管理 API（成员 C）。
 *
 * 作用：封装教师端考试与批阅接口、学生端作答与成绩接口；类型与后端 DTO 对齐。
 */
import { api } from '@/api/http'
import type { AnswerMode, Difficulty, QuestionOption } from '@/api/question'

export type ExamStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'ENDED'
export type SubmissionStatus = 'SUBMITTED' | 'GRADED'

export const examStatusLabels: Record<ExamStatus, string> = {
  NOT_STARTED: '未开始',
  IN_PROGRESS: '进行中',
  ENDED: '已结束',
}

export const submissionStatusLabels: Record<SubmissionStatus, string> = {
  SUBMITTED: '待批阅',
  GRADED: '已出分',
}

export interface ClassBrief {
  id: number
  name: string
  grade: string
  major: string
  studentCount: number
}

export interface ExamQuestionPayload {
  questionId: number
  score: number
}

export interface ExamPayload {
  name: string
  courseName: string
  durationMinutes: number
  startTime: string
  endTime: string
  classIds: number[]
  questions: ExamQuestionPayload[]
}

export interface ExamListItem {
  id: number
  name: string
  courseName: string
  durationMinutes: number
  startTime: string
  endTime: string
  status: ExamStatus
  classNames: string[]
  questionCount: number
  totalScore: number
  studentCount: number
  submittedCount: number
  gradedCount: number
}

export interface ExamQuestionDetail {
  questionId: number
  stem: string
  answerMode: AnswerMode
  difficulty: Difficulty
  bankName: string
  typeName: string
  options: QuestionOption[]
  answer: string
  analysis: string | null
  score: number
  sortOrder: number
}

export interface ExamDetail {
  id: number
  name: string
  courseName: string
  durationMinutes: number
  startTime: string
  endTime: string
  status: ExamStatus
  classes: ClassBrief[]
  questions: ExamQuestionDetail[]
  totalScore: number
  studentCount: number
  submittedCount: number
  canModify: boolean
  createdAt: string
  updatedAt: string
}

export interface ExamQuery {
  courseName?: string
  status?: ExamStatus | ''
  keyword?: string
}

export interface StudentExamItem {
  id: number
  name: string
  courseName: string
  durationMinutes: number
  startTime: string
  endTime: string
  status: ExamStatus
  totalScore: number
  questionCount: number
  submissionStatus: SubmissionStatus | null
  myTotalScore: number | null
  canTake: boolean
}

export interface StudentQuestionView {
  questionId: number
  stem: string
  answerMode: AnswerMode
  options: QuestionOption[]
  score: number
  sortOrder: number
}

export interface StudentExamDetail {
  id: number
  name: string
  courseName: string
  durationMinutes: number
  startTime: string
  endTime: string
  status: ExamStatus
  totalScore: number
  questions: StudentQuestionView[]
}

export interface StudentAnswerPayload {
  questionId: number
  answerText: string
}

export interface ResultAnswerDetail {
  questionId: number
  stem: string
  answerMode: AnswerMode
  options: QuestionOption[]
  myAnswer: string | null
  correctAnswer: string | null
  analysis: string | null
  isCorrect: boolean | null
  earnedScore: number | null
  fullScore: number
  pending: boolean
}

export interface ExamResult {
  examId: number
  examName: string
  courseName: string
  fullScore: number
  status: SubmissionStatus
  objectiveScore: number
  subjectiveScore: number
  totalScore: number
  submittedAt: string
  gradedAt: string | null
  answers: ResultAnswerDetail[]
}

export interface SubmissionListItem {
  id: number
  studentId: number
  studentNo: string
  studentName: string
  status: SubmissionStatus
  objectiveScore: number
  subjectiveScore: number
  totalScore: number
  submittedAt: string
  gradedAt: string | null
  pendingSubjectiveCount: number
}

export interface SubmissionAnswerDetail {
  answerId: number
  questionId: number
  stem: string
  answerMode: AnswerMode
  options: QuestionOption[]
  myAnswer: string | null
  correctAnswer: string
  analysis: string | null
  isCorrect: boolean | null
  earnedScore: number | null
  fullScore: number
  pending: boolean
}

export interface SubmissionDetail {
  id: number
  examId: number
  examName: string
  studentId: number
  studentNo: string
  studentName: string
  status: SubmissionStatus
  objectiveScore: number
  subjectiveScore: number
  totalScore: number
  submittedAt: string
  gradedAt: string | null
  answers: SubmissionAnswerDetail[]
}

export interface GradeItem {
  answerId: number
  score: number
}

export interface ScoreBucket {
  label: string
  count: number
}

export interface QuestionAnalysisItem {
  questionId: number
  stem: string
  answerMode: AnswerMode
  difficulty: Difficulty
  fullScore: number
  submittedCount: number
  correctCount: number | null
  correctRate: number | null
  gradedCount: number | null
  pendingCount: number | null
  avgScore: number | null
}

export interface ExamAnalysis {
  examId: number
  examName: string
  fullScore: number
  passLine: number
  studentCount: number
  submittedCount: number
  gradedCount: number
  pendingCount: number
  avgScore: number | null
  maxScore: number | null
  minScore: number | null
  passRate: number | null
  distribution: ScoreBucket[]
  questions: QuestionAnalysisItem[]
}

export function listExams(query: ExamQuery = {}) {
  return api.get<ExamListItem[]>('/exams', {
    courseName: query.courseName?.trim() || undefined,
    status: query.status || undefined,
    keyword: query.keyword?.trim() || undefined,
  })
}

export function createExam(payload: ExamPayload) {
  return api.post<ExamDetail>('/exams', payload)
}

export function getExam(examId: number) {
  return api.get<ExamDetail>(`/exams/${examId}`)
}

export function updateExam(examId: number, payload: ExamPayload) {
  return api.put<ExamDetail>(`/exams/${examId}`, payload)
}

export function deleteExam(examId: number) {
  return api.delete<null>(`/exams/${examId}`)
}

export function listSubmissions(examId: number) {
  return api.get<SubmissionListItem[]>(`/exams/${examId}/submissions`)
}

export function getSubmission(submissionId: number) {
  return api.get<SubmissionDetail>(`/exams/submissions/${submissionId}`)
}

export function gradeSubmission(submissionId: number, answers: GradeItem[]) {
  return api.post<SubmissionDetail>(`/exams/submissions/${submissionId}/grade`, { answers })
}

export function getAnalysis(examId: number) {
  return api.get<ExamAnalysis>(`/exams/${examId}/analysis`)
}

export function listStudentExams() {
  return api.get<StudentExamItem[]>('/exams/student')
}

export function getStudentExam(examId: number) {
  return api.get<StudentExamDetail>(`/exams/student/${examId}`)
}

export function submitExam(examId: number, answers: StudentAnswerPayload[]) {
  return api.post<ExamResult>(`/exams/student/${examId}/submit`, { answers })
}

export function getStudentResult(examId: number) {
  return api.get<ExamResult>(`/exams/student/${examId}/result`)
}
