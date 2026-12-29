/**
 * 日期展示工具。
 * 作用：把后端 yyyy-MM-dd HH:mm:ss 字符串安全格式化为页面需要的日期/日期时间。
 */
export function formatDate(value: string | null | undefined): string {
  return value ? value.slice(0, 10) : '—'
}

export function formatDateTime(value: string | null | undefined): string {
  return value ? value.slice(0, 16).replace('T', ' ') : '—'
}
