import { api } from '@/api/http'

export type CourseStatus = 'DRAFT' | 'ACTIVE' | 'ARCHIVED'

export interface CourseListItem {
  id: number
  name: string
  status: CourseStatus
}

export interface CoursePage {
  items: CourseListItem[]
  total: number
  page: number
  size: number
}

export interface CourseListQuery {
  page: number
  size: number
  keyword?: string
}

export interface CourseDraftRequest {
  name: string
  outline?: string | null
  introHtml?: string | null
  classIds?: number[]
}

export interface CourseClass {
  id: number
  name: string
  grade: string
  major: string
}

export interface CourseHistoryItem {
  id: number
  title: string
}

export interface CourseDetail extends CourseListItem {
  teacherId: number
  teacherName: string | null
  outline: string | null
  introHtml: string | null
  classes: CourseClass[]
  assignmentHistory: CourseHistoryItem[]
  examHistory: CourseHistoryItem[]
}

export type CourseStatusTarget = 'ACTIVE' | 'ARCHIVED'

/** 当前教师由后端从登录态识别，列表请求不传教师 ID。 */
export function listMyCourses(query: CourseListQuery) {
  return api.get<CoursePage>('/courses', { ...query })
}

export function createCourseDraft(payload: CourseDraftRequest) {
  return api.post<CourseDetail>('/courses', payload)
}

export function getCourseDetail(courseId: number) {
  return api.get<CourseDetail>(`/courses/${courseId}`)
}

export function updateCourseDraft(courseId: number, payload: CourseDraftRequest) {
  return api.put<CourseDetail>(`/courses/${courseId}`, payload)
}

export function changeCourseStatus(courseId: number, status: CourseStatusTarget) {
  return api.put<CourseListItem>(`/courses/${courseId}/status`, { status })
}

export function deleteCourse(courseId: number) {
  return api.delete<null>(`/courses/${courseId}`)
}
