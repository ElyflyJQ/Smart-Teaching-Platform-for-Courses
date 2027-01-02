/**
 * 九个业务功能与四位负责人的前端外壳目录。
 *
 * 作用：
 * 1. 作为侧边导航、仪表盘卡片和占位页的统一元数据来源；
 * 2. status=ready 表示已接入真实业务，shell 表示仍为待实现外壳（当前仅 D 的知识图谱/实验）；
 * 3. allowedRoles 用于隐藏当前角色没有权限的导航入口（后端仍会独立校验）。
 */
import type { Role } from '@/api/auth'

export interface ModuleCard {
  key: string
  title: string
  owner: 'A' | 'B' | 'C' | 'D'
  ownerLabel: string
  path: string
  status: 'ready' | 'shell'
  allowedRoles?: Role[]
  summary: string
  scope: string[]
}

export const moduleCatalog: ModuleCard[] = [
  {
    key: 'user',
    title: '个人中心',
    owner: 'A',
    ownerLabel: 'A · 平台与班级',
    path: '/modules/user',
    status: 'ready',
    allowedRoles: ['ADMIN', 'TEACHER', 'STUDENT'],
    summary: '真实的 JWT 登录态、查看与修改个人资料、修改密码。',
    scope: [
      '查看当前登录账号与角色资料',
      '修改本人真实姓名、邮箱、手机号',
      '验证原密码后修改登录密码',
    ],
  },
  {
    key: 'schoolclass',
    title: '班级与学生管理',
    owner: 'A',
    ownerLabel: 'A · 平台与班级',
    path: '/modules/schoolclass',
    status: 'ready',
    allowedRoles: ['TEACHER', 'ADMIN'],
    summary: '按年级/专业维护班级、学生名单及班级与课程关联。',
    scope: [
      '班级列表按年级、班级分组展示',
      '班级详情、创建及关联班主任教师账号',
      '按学号添加学生或从班级移除学生',
    ],
  },
  {
    key: 'course',
    title: '课程管理',
    owner: 'B',
    ownerLabel: 'B · 教学与 AI',
    path: '/modules/course',
    status: 'ready',
    allowedRoles: ['TEACHER', 'ADMIN'],
    summary: '维护课程信息、富文本介绍、课程状态与关联班级。',
    scope: [
      '课程列表搜索、删除、课程状态管理',
      '课程详情：大纲、教师、班级、历史作业与考试',
      '创建/编辑课程和富文本课程介绍',
    ],
  },
  {
    key: 'assignment',
    title: '作业管理',
    owner: 'B',
    ownerLabel: 'B · 教学与 AI',
    path: '/modules/assignment',
    status: 'ready',
    allowedRoles: ['TEACHER', 'STUDENT', 'ADMIN'],
    summary: '教师发布与批改作业，学生提交作业并查看反馈。',
    scope: [
      '作业列表按课程、班级、提交状态筛选',
      '作业创建、截止时间、已提交/总人数统计',
      '查看单个提交、0–100 分评分与评语',
    ],
  },
  {
    key: 'ai',
    title: '课程 AI 助教',
    owner: 'B',
    ownerLabel: 'B · 教学与 AI',
    path: '/modules/ai',
    status: 'ready',
    allowedRoles: ['STUDENT', 'TEACHER', 'ADMIN'],
    summary: '会话、历史与菜单，根据作业题目生成 AI 解析。',
    scope: [
      'AI 会话页、会话历史、会话菜单',
      '根据作业题目自动生成解析',
      'Java 后端调用外部模型，密钥仅存于环境变量',
    ],
  },
  {
    key: 'question',
    title: '题型和题库管理',
    owner: 'C',
    ownerLabel: 'C · 测评',
    path: '/modules/question',
    status: 'ready',
    allowedRoles: ['TEACHER', 'ADMIN'],
    summary: '按课程维护题型和题库，录入题目并支持批量改难度、移动和删除。',
    scope: [
      '题型列表按课程、关键词筛选，弹窗新建和编辑题型',
      '题型下的题库列表、题目分页列表，按难度、关键词搜索',
      '录入题干、选项、答案、解析、难度；批量改难度、移动、删除',
    ],
  },
  {
    key: 'exam',
    title: '考试管理',
    owner: 'C',
    ownerLabel: 'C · 测评',
    path: '/modules/exam',
    status: 'ready',
    allowedRoles: ['TEACHER', 'STUDENT', 'ADMIN'],
    summary: '教师创建考试并组卷，学生在线作答，客观题自动判分、主观题教师批阅，出分后看结果分析。',
    scope: [
      '按课程、状态筛选考试，创建考试关联班级并选题设分值',
      '学生查看班级考试、在线作答交卷、查看成绩与逐题对照',
      '教师查看交卷列表、主观题打分、结果分析（平均分/及格率/分数段/逐题正确率）',
    ],
  },
  {
    key: 'knowledge',
    title: '课程知识图谱',
    owner: 'D',
    ownerLabel: 'D · 图谱与实验',
    allowedRoles: ['TEACHER','STUDENT'],
    path: '/modules/knowledge',
    status: 'ready',
    summary: '按章维护知识点，并在作业、题目、实验中建立关联。',
    scope: [
      '按章显示知识点、章节/知识点编辑、详情和搜索',
      '统一知识点关联接口',
      '提供知识点选择与展示组件给其他模块接入',
    ],
  },
  {
    key: 'experiment',
    title: '实验与在线评测',
    owner: 'D',
    ownerLabel: 'D · 图谱与实验',
    allowedRoles: ['TEACHER','STUDENT'],
    path: '/modules/experiment',
    status: 'ready',
    summary: '实验创建、学生代码输入、本地执行与评测结果展示。',
    scope: [
      '实验列表、创建、详情',
      '学生代码输入与提交',
      '调用受限本地进程执行并展示评测结果',
    ],
  },
]

/** 按模块 key 查找目录项；未知 key 返回 undefined。 */
export function findModule(key: string): ModuleCard | undefined {
  return moduleCatalog.find((item) => item.key === key)
}
