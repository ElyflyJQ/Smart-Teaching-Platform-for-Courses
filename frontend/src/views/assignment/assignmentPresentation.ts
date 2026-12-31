import type { AssignmentStatus } from '@/api/assignment'

export const statusDisplay = {
  NOT_STARTED: { label: '未开始', type: 'info' },
  IN_PROGRESS: { label: '进行中', type: 'success' },
  CLOSED: { label: '已截止', type: 'warning' },
} as const satisfies Record<AssignmentStatus, { label: string; type: 'info' | 'success' | 'warning' }>

export const statusOptions = Object.keys(statusDisplay) as AssignmentStatus[]

export function showAssignmentTime(value: string | null) {
  // 接口是教学平台时间（Asia/Shanghai）的本地日期时间，不再经浏览器时区换算。
  return value ? value.replace('T', ' ') : '—'
}
