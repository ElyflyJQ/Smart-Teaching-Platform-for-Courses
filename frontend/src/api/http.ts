/**
 * Axios 公共实例（前端 API 请求统一出口）。
 *
 * 作用：统一 baseURL、超时和后续认证头/错误处理。开发环境经 Vite 代理到 8081；
 * 打包后与后端同源，因此 baseURL 使用相对路径 /api。
 *
 * 后续约定：
 * - 各成员在 src/api/<模块>.ts 中封装自己的接口和 TypeScript 类型；
 * - 成员 A 实现登录后，在请求拦截器中附带 Authorization: Bearer <token>；
 * - 统一处理 401 跳转登录、403 提示和业务错误，不要在页面重复写 fetch。
 */
import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 15_000,
})

// TODO(A): 请求拦截器——读取 auth store 的 token 并附加 Authorization 请求头。
// TODO(全组): 响应拦截器——按 ApiResponse 的 code/message 统一提示与跳转。

export default http

