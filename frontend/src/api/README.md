# API 封装约定

当前只有公共 `http.ts`，不会调用任何业务接口。

进入各自模块开发后，每人新增并只维护自己的文件：

| 成员 | 文件 | 覆盖范围 |
|---|---|---|
| A | `auth.ts`、`user.ts`、`schoolclass.ts` | 登录注册、用户、班级和学生 |
| B | `course.ts`、`assignment.ts`、`ai.ts` | 课程、作业、AI 助教 |
| C | `question.ts`、`exam.ts` | 题型题库、考试 |
| D | `knowledge.ts`、`experiment.ts`、`judge.ts` | 知识图谱、实验、评测结果 |

要求：

1. 每个文件顶部写清作用、负责人、对应后端 Controller 与 `/api` 前缀；
2. 请求和响应必须有 TypeScript 类型，不把 `any` 扩散到页面；
3. 业务代码只通过本目录函数访问后端，不在 `.vue` 文件里直接拼接 URL；
4. 未实现接口不要返回假成功，可在外壳阶段继续使用后端 `_shell` 501 占位。
