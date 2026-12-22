/**
 * 九个业务功能与四位负责人的前端外壳目录。
 *
 * 作用：
 * 1. 作为侧边导航、仪表盘卡片和占位页的统一元数据来源；
 * 2. 仅描述分工与待实现范围，不包含任何业务数据或真实接口调用；
 * 3. 后续页面正式实现后保留标题/负责人，删除占位页即可，不影响导航约定。
 */
export interface ModuleCard {
  key: string
  title: string
  owner: 'A' | 'B' | 'C' | 'D'
  ownerLabel: string
  path: string
  summary: string
  scope: string[]
}

export const moduleCatalog: ModuleCard[] = [
  {
    key: 'user',
    title: '用户与认证',
    owner: 'A',
    ownerLabel: 'A · 平台与班级',
    path: '/modules/user',
    summary: '教师/学生登录、教师注册、个人信息与账号管理。',
    scope: [
      '教师/学生登录、教师注册、个人信息、修改密码',
      '教师导入班级名单时批量建立学生账号',
      'ADMIN / TEACHER / STUDENT 三种角色的权限外壳',
    ],
  },
  {
    key: 'schoolclass',
    title: '班级与学生管理',
    owner: 'A',
    ownerLabel: 'A · 平台与班级',
    path: '/modules/schoolclass',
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
    summary: '按课程、题型、题库组织题目并支持批量操作。',
    scope: [
      '题型列表、题库列表',
      '录入题干、选项、答案、解析、难度',
      '题目批量操作页',
    ],
  },
  {
    key: 'exam',
    title: '考试管理',
    owner: 'C',
    ownerLabel: 'C · 测评',
    path: '/modules/exam',
    summary: '创建考试并关联班级与题库，展示详情和结果分析。',
    scope: [
      '按课程、状态筛选考试列表',
      '创建考试：时长、起止时间、课程/班级、题型与题目',
      '考试详情与学生作答、结果分析（细节待确认）',
    ],
  },
  {
    key: 'knowledge',
    title: '课程知识图谱',
    owner: 'D',
    ownerLabel: 'D · 图谱与实验',
    path: '/modules/knowledge',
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
    path: '/modules/experiment',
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

