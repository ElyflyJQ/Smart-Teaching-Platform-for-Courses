import { api } from '@/api/http'

export type AssignmentStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'CLOSED'
export type AssignmentSubmissionStatus = 'SUBMITTED' | 'NOT_SUBMITTED'

export interface AssignmentPage<T> {
  items: T[]
  total: number
  page: number
  size: number
}

export interface AssignmentFilters {
  page: number
  size: number
  courseId?: number
  classId?: number
  status?: AssignmentStatus
  submissionStatus?: AssignmentSubmissionStatus
}

export interface AssignmentListItem {
  id: number
  courseId: number
  courseName: string
  classId: number
  className: string
  title: string
  startAt: string
  deadline: string
  status: AssignmentStatus
  submittedCount: number
  studentCount: number
  mySubmitted: boolean | null
}

export interface AssignmentOptions {
  courses: Array<{ id: number; name: string }>
  classes: Array<{ courseId: number; id: number; name: string; grade: string; major: string }>
}

export interface AssignmentSaveRequest {
  knowledgeIds?: number[]
  courseId: number
  classId: number
  title: string
  requirement: string
  startAt: string
  deadline: string
}

export interface AssignmentSubmission {
  id: number
  content: string
  submittedAt: string
  score: number | null
  comment: string | null
  gradedBy: number | null
  gradedAt: string | null
}

export interface AssignmentDetail {
  knowledge: import('@/components/knowledge/KnowledgeSelector.vue').Chapter[]
  assignment: AssignmentListItem
  requirement: string
  mySubmission: AssignmentSubmission | null
}

export interface AssignmentRosterItem {
  studentId: number
  studentName: string
  studentNo: string | null
  enrolled: boolean
  submissionId: number | null
  content: string | null
  submittedAt: string | null
  score: number | null
  comment: string | null
  gradedBy: number | null
  gradedAt: string | null
}

export function listAssignments(filters: AssignmentFilters) {
  return api.get<AssignmentPage<AssignmentListItem>>('/assignments', { ...filters })
}

export function getAssignmentOptions() {
  return api.get<AssignmentOptions>('/assignments/options')
}

export function getAssignmentDetail(id: number) {
  return api.get<AssignmentDetail>(`/assignments/${id}`)
}

export function createAssignment(request: AssignmentSaveRequest) {
  return api.post<AssignmentDetail>('/assignments', request)
}

export function updateAssignment(id: number, request: AssignmentSaveRequest) {
  return api.put<AssignmentDetail>(`/assignments/${id}`, request)
}

export function submitAssignment(id: number, content: string) {
  return api.put<AssignmentSubmission>(`/assignments/${id}/submission`, { content })
}

export function listAssignmentRoster(id: number, page: number, size: number) {
  return api.get<AssignmentPage<AssignmentRosterItem>>(`/assignments/${id}/submissions`, { page, size })
}

export function gradeAssignment(id: number, studentId: number, score: number, comment: string | null) {
  return api.put<AssignmentSubmission>(`/assignments/${id}/submissions/${studentId}/grade`, { score, comment })
}
