# API 封装约定

公共 `http.ts` 已由成员 A 实现：自动附带 JWT、解包 `ApiResponse`、统一抛出 `ApiError`、401 清理会话。A 的 `auth.ts`、`user.ts`、`schoolclass.ts` 已是真实可用接口。

进入各自模块开发后，每人新增并只维护自己的文件：

| 成员 | 文件 | 覆盖范围 |
|---|---|---|
| A | `auth.ts`、`user.ts`、`schoolclass.ts`、`admin.ts` | **已实现**：登录注册、个人资料、教师选项、班级和学生、管理员用户管理 |
| B | `course.ts`、`assignment.ts`、`ai.ts` | 课程、作业、AI 助教 |
| C | `question.ts`、`exam.ts` | 题型题库、考试 |
| D | `knowledge.ts`、`experiment.ts`、`judge.ts` | 知识图谱、实验、评测结果 |

要求：

1. 每个文件顶部写清作用、负责人、对应后端 Controller 与 `/api` 前缀；
2. 请求和响应必须有 TypeScript 类型，不把 `any` 扩散到页面；
3. 业务代码只通过本目录函数访问后端，不在 `.vue` 文件里直接拼接 URL；
4. B/C/D 尚未实现的接口不要返回假成功，可继续使用后端 `_shell` 501 占位。
