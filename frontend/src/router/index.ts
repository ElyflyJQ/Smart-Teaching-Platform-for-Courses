/**
 * Vue Router 路由与前端访问守卫（成员 A）。
 *
 * 作用：
 * - 使用 hash 模式，打入 Spring Boot jar 后刷新无需 history fallback；
 * - 未登录访问业务页时跳转到 /login 并保留 redirect；
 * - meta.roles 限制页面只对指定角色显示（后端仍有独立的 401/403 校验）；
 * - A 的个人中心、班级列表、班级详情和 C 的题型题库、考试管理已是真实页面，其余模块仍为占位外壳。
 */
import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'
import type { Role } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    public?: boolean
    roles?: Role[]
    activeMenu?: string
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/auth/RegisterView.vue'),
    meta: { title: '教师注册', public: true },
  },
  {
    path: '/forbidden',
    name: 'forbidden',
    component: () => import('@/views/error/ForbiddenView.vue'),
    meta: { title: '无权访问', public: true },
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
        meta: { title: '工作台' },
      },
      {
        path: 'modules/user',
        name: 'profile',
        component: () => import('@/views/user/ProfileView.vue'),
        meta: { title: '个人中心' },
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('@/views/admin/UserManagementView.vue'),
        meta: { title: '用户管理', roles: ['ADMIN'] },
      },
      {
        path: 'modules/schoolclass',
        name: 'schoolclass-list',
        component: () => import('@/views/schoolclass/SchoolClassListView.vue'),
        meta: { title: '班级与学生管理', roles: ['TEACHER', 'ADMIN'] },
      },
      {
        path: 'modules/schoolclass/:id',
        name: 'schoolclass-detail',
        component: () => import('@/views/schoolclass/SchoolClassDetailView.vue'),
        meta: {
          title: '班级详情',
          roles: ['TEACHER', 'ADMIN'],
          activeMenu: '/modules/schoolclass',
        },
      },
      {
        path: 'modules/course',
        name: 'course-shell',
        component: () => import('@/views/course/CourseShellView.vue'),
        meta: { title: '课程管理', roles: ['TEACHER', 'ADMIN'] },
      },
      {
        path: 'modules/assignment',
        name: 'assignment-shell',
        component: () => import('@/views/assignment/AssignmentShellView.vue'),
        meta: { title: '作业管理', roles: ['TEACHER', 'STUDENT', 'ADMIN'] },
      },
      {
        path: 'modules/ai',
        name: 'ai-shell',
        component: () => import('@/views/ai/AiAssistantShellView.vue'),
        meta: { title: '课程 AI 助教', roles: ['STUDENT', 'TEACHER', 'ADMIN'] },
      },
      {
        path: 'modules/question',
        name: 'question-types',
        component: () => import('@/views/question/QuestionTypeListView.vue'),
        meta: { title: '题型和题库管理', roles: ['TEACHER', 'ADMIN'] },
      },
      {
        path: 'modules/question/types/:typeId',
        name: 'question-banks',
        component: () => import('@/views/question/QuestionBankListView.vue'),
        meta: { title: '题库管理', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/question' },
      },
      {
        path: 'modules/question/banks/:bankId',
        name: 'question-list',
        component: () => import('@/views/question/QuestionListView.vue'),
        meta: { title: '题目列表', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/question' },
      },
      {
        path: 'modules/question/new',
        name: 'question-create',
        component: () => import('@/views/question/QuestionFormView.vue'),
        meta: { title: '新建题目', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/question' },
      },
      {
        path: 'modules/question/batch',
        name: 'question-batch',
        component: () => import('@/views/question/QuestionBatchView.vue'),
        meta: { title: '批量操作题目', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/question' },
      },
      {
        path: 'modules/question/:id/edit',
        name: 'question-edit',
        component: () => import('@/views/question/QuestionFormView.vue'),
        meta: { title: '编辑题目', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/question' },
      },
      {
        path: 'modules/exam',
        name: 'exam-list',
        component: () => import('@/views/exam/ExamListView.vue'),
        meta: { title: '考试管理', roles: ['TEACHER', 'STUDENT', 'ADMIN'] },
      },
      {
        path: 'modules/exam/create',
        name: 'exam-create',
        component: () => import('@/views/exam/ExamCreateView.vue'),
        meta: { title: '创建考试', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/exam' },
      },
      {
        path: 'modules/exam/:id',
        name: 'exam-detail',
        component: () => import('@/views/exam/ExamDetailView.vue'),
        meta: { title: '考试详情与批阅', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/exam' },
      },
      {
        path: 'modules/exam/:id/edit',
        name: 'exam-edit',
        component: () => import('@/views/exam/ExamCreateView.vue'),
        meta: { title: '编辑考试', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/exam' },
      },
      {
        path: 'modules/exam/:id/analysis',
        name: 'exam-analysis',
        component: () => import('@/views/exam/ExamAnalysisView.vue'),
        meta: { title: '考试结果分析', roles: ['TEACHER', 'ADMIN'], activeMenu: '/modules/exam' },
      },
      {
        path: 'modules/exam/:id/take',
        name: 'exam-take',
        component: () => import('@/views/exam/ExamTakeView.vue'),
        meta: { title: '考试作答', roles: ['STUDENT'], activeMenu: '/modules/exam' },
      },
      {
        path: 'modules/exam/:id/result',
        name: 'exam-result',
        component: () => import('@/views/exam/ExamResultView.vue'),
        meta: { title: '考试结果', roles: ['STUDENT'], activeMenu: '/modules/exam' },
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
    meta: { title: '页面不存在', public: true },
  },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const auth = useAuthStore()

  if (to.meta.public) {
    if (auth.isAuthenticated && (to.name === 'login' || to.name === 'register')) {
      return { name: 'dashboard' }
    }
    return true
  }

  if (!auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  const allowedRoles = to.meta.roles
  if (allowedRoles && !allowedRoles.includes(auth.role)) {
    return { name: 'forbidden', query: { from: to.fullPath } }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 课程智慧教学平台` : '课程智慧教学平台'
})

export default router
