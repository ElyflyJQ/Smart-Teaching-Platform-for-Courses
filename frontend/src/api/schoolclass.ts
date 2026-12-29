/**
 * 班级与学生管理 API（成员 A）。
 *
 * 作用：封装班级列表/创建/详情、添加/移除学生、导入名单；所有类型与后端 DTO 对齐。
 */
import { api } from '@/api/http'

export interface ClassListItem {
  id: number
  name: string
  grade: string
  major: string
  headTeacherId: number
  headTeacherName: string
  studentCount: number
  foundedAt: string
}

export interface StudentMember {
  id: number
  username: string
  studentNo: string
  realName: string
  email: string | null
  phone: string | null
  status: number
  joinedAt: string
}

export interface ClassDetail {
  basic: ClassListItem
  students: StudentMember[]
}

export interface CreateClassPayload {
  grade: string
  major: string
  name: string
  headTeacherId: number
}

export interface ClassQuery {
  grade?: string
  major?: string
  keyword?: string
}

export interface ImportItem {
  studentNo: string
  realName: string
}

export interface ImportSuccess {
  studentNo: string
  realName: string
  username: string
  initialPassword: string
}

export interface ImportFailure {
  studentNo: string
  realName: string
  reason: string
}

export interface ImportResult {
  total: number
  successCount: number
  failureCount: number
  successes: ImportSuccess[]
  failures: ImportFailure[]
}

export function listClasses(query: ClassQuery = {}) {
  return api.get<ClassListItem[]>('/classes', { ...query })
}

export function createClass(payload: CreateClassPayload) {
  return api.post<ClassDetail>('/classes', payload)
}

export function getClassDetail(classId: number) {
  return api.get<ClassDetail>(`/classes/${classId}`)
}

export function addStudent(classId: number, studentNo: string) {
  return api.post<StudentMember>(`/classes/${classId}/students`, { studentNo })
}

export function removeStudent(classId: number, studentId: number) {
  return api.delete<null>(`/classes/${classId}/students/${studentId}`)
}

export function importStudents(classId: number, students: ImportItem[]) {
  return api.post<ImportResult>(`/classes/${classId}/students/import`, { students })
}

