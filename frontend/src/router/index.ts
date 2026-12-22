/**
 * Vue Router 路由表外壳。
 *
 * 作用：
 * - 使用 hash 模式，打包进 Spring Boot jar 后刷新无需额外 history fallback；
 * - /login 为登录页外壳，/dashboard 为外壳首页；
 * - /modules/** 的每个业务页面当前由独立占位组件提供；
 * - TODO(A)：在 beforeEach 中接入真实登录态、角色与页面权限，当前不拦截访问。
 */
import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: { title: '登录（外壳）' },
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '项目外壳总览' },
      },
      {
        path: 'modules/user',
        name: 'user-shell',
        component: () => import('@/views/user/UserShellView.vue'),
        meta: { title: '用户与认证' },
      },
      {
        path: 'modules/schoolclass',
        name: 'schoolclass-shell',
        component: () => import('@/views/schoolclass/SchoolClassShellView.vue'),
        meta: { title: '班级与学生管理' },
      },
      {
        path: 'modules/course',
        name: 'course-shell',
        component: () => import('@/views/course/CourseShellView.vue'),
        meta: { title: '课程管理' },
      },
      {
        path: 'modules/assignment',
        name: 'assignment-shell',
        component: () => import('@/views/assignment/AssignmentShellView.vue'),
        meta: { title: '作业管理' },
      },
      {
        path: 'modules/ai',
        name: 'ai-shell',
        component: () => import('@/views/ai/AiAssistantShellView.vue'),
        meta: { title: '课程 AI 助教' },
      },
      {
        path: 'modules/question',
        name: 'question-shell',
        component: () => import('@/views/question/QuestionBankShellView.vue'),
        meta: { title: '题型和题库管理' },
      },
      {
        path: 'modules/exam',
        name: 'exam-shell',
        component: () => import('@/views/exam/ExamShellView.vue'),
        meta: { title: '考试管理' },
      },
      {
        path: 'modules/knowledge',
        name: 'knowledge-shell',
        component: () => import('@/views/knowledge/KnowledgeGraphShellView.vue'),
        meta: { title: '课程知识图谱' },
      },
      {
        path: 'modules/experiment',
        name: 'experiment-shell',
        component: () => import('@/views/experiment/ExperimentShellView.vue'),
        meta: { title: '实验与在线评测' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/error/NotFoundView.vue'),
    meta: { title: '页面不存在' },
  },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

// TODO(A): router.beforeEach —— 校验真实 token 与角色，未登录跳 /login，越权跳 403。
// 当前外壳故意不拦截，方便直接预览全部模块占位页。

export default router
