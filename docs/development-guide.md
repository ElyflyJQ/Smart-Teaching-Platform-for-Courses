# 成员开发指南

## 1. 先认领边界

| 成员 | 业务线 | 先读这些模块说明 |
|---|---|---|
| A | 平台基础、用户与班级 | `backend/.../module/user/package-info.java`、`schoolclass/package-info.java`、`security/` |
| B | 课程、作业、AI 助教 | `module/course`、`assignment`、`ai` 的 `package-info.java` |
| C | 题型题库、考试 | `module/question`、`exam` 的 `package-info.java` |
| D | 知识图谱、实验与评测 | `module/knowledge`、`experiment`、`judge` 的 `package-info.java` |

每个 `package-info.java` 顶部列出范围、数据归属、依赖约定；Controller/Service 顶部列出负责人、当前仅为外壳；本文件给通用开发步骤。

## 2. 从占位到真实模块的标准步骤

以 B 的作业模块为例，其余模块相同：

1. **先写验收清单**：在 `docs/modules/assignment.md` 记录页面、角色、字段、筛选、状态时间规则、异常和待老师确认点。
2. **设计表与迁移**：新增 `backend/src/main/resources/db/migration/V<yyyyMMddHHmmss>__b_assignment.sql`；先在本地 MySQL 验证，不改已合并脚本。
3. **建 entity / mapper / dto / enums**：替换对应 package 的占位说明；Mapper 继承 MyBatis-Plus `BaseMapper<Entity>`，只操作本模块表。DTO 用 Jakarta Validation 标注约束。
4. **声明并实现 service**：新增 `AssignmentServiceImpl implements AssignmentService`；`@Transactional` 放在具体写操作方法；校验当前用户角色和数据归属；失败抛 `BusinessException`。
5. **写 controller**：替换 `_shell` 占位方法，设计 REST 接口，返回 `ApiResponse<T>` 或 `PageResponse<T>`；加 `@Valid`、`@PreAuthorize` 等。
6. **前端接口封装**：新增 `frontend/src/api/assignment.ts`，只在这里调用 `http` 并声明 TS 类型。
7. **替换占位页面**：在 `views/assignment/` 建列表、创建、详情、批改等页面，路由指向真实页面；占位 `AssignmentShellView.vue` 可删。
8. **自测、文档、PR**：填演示数据走通正常/异常/越权；更新 Swagger 注释与模块说明；从最新 main 同步后提交小 PR，CI 绿灯并由另一人评审。

## 3. 分层职责

- **Controller**：HTTP 方法/路径、参数绑定、校验、权限注解、调用 service、返回统一壳；不写 SQL 或业务分支。
- **Service**：业务规则、状态变化、数据归属、事务；可以调用本模块 mapper 或对方 `api` 端口。
- **Mapper**：数据访问；复杂多表只 join 本模块拥有或只读查询视图，禁止写别人的表。
- **Entity**：与表一一对应，不放给前端的字段，不承担业务行为。
- **DTO**：请求/响应契约；嵌套校验加 `@Valid`；不要直接序列化含密码哈希的 UserEntity。
- **api 包**：暴露给其他模块的只读服务/DTO。不要跨模块注入 Mapper。

## 4. 约定速查

### 4.1 返回与错误

```java
return ApiResponse.success(data);
return PageResponse.of(items, total, page, size);
throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己负责的课程");
```

- 未实现接口保留 `_shell` 的 `ApiResponse.notImplemented(...)`，不要返回假数据冒充完成；
- 业务校验失败使用 4xxxx 错误码，系统异常由 `GlobalExceptionHandler` 记日志并返回 50000，不回传堆栈；
- 分页参数统一从 1 开始、size 上限 100。

### 4.2 状态与时间

- 作业：未开始 / 进行中 / 已截止；考试：未开始 / 进行中 / 已结束，可按当前时间与起止时间计算，避免依赖定时任务。
- 状态值用各自模块的 enum，接口返回稳定英文枚举或约定编码，前端显示中文；具体编码在模块验收清单中冻结。
- 日期格式全局 `yyyy-MM-dd HH:mm:ss`，Asia/Shanghai；数据库字段与时区团队统一后再建表。
- 集合/批量操作必须限定本人有权访问的记录 ID，不能依据前端传来的教师 ID 直接信任。

### 4.3 数据库迁移

```text
V20261222100000__a_user_and_class.sql
V20261222101000__b_course_assignment_ai.sql
V20261222102000__c_question_exam.sql
V20261222103000__d_knowledge_experiment_judge.sql
```

- 时间戳全局唯一，顺序递增；一人可拆多个迁移，不共享一个文件同时修改；
- 文件顶部用 SQL 注释写明作用、负责人、涉及表；
- 不预埋大而全字段；外键是否使用由全组统一，至少建必要唯一索引和查询索引；
- 演示数据用仓库脚本/迁移准备，不在演示电脑手动拼数据；不把本机 MySQL 数据目录提交。

### 4.4 前端约定

- Vue 3 `<script setup lang="ts">`，组件名 PascalCase，目录/文件名与本仓库一致；
- 业务请求只经 `src/api/<模块>.ts`，统一 Axios 实例 `http.ts`；
- 全局状态仅放真实登录态等跨页状态，页面列表/表单状态留在页面；
- 颜色、间距优先用 `global.css` 的 CSS 变量；不要各页面重造一套主题；
- 可用组件：Element Plus；计划中按需引入富文本、Monaco Editor、ECharts，未实现前不安装无用依赖；
- 占位页使用 `ModuleShell`，真实开发完成后删除对应 `*ShellView.vue` 或改路由到真实页；
- 当前 `auth.ts` 和登录按钮只做预览，不能声称已实现认证。

## 5. Git / PR / CI

1. 从 `main` 建分支：`feat/a-user-auth`、`feat/b-assignment`、`feat/c-exam`、`feat/d-judge`；修复用 `fix/...`。
2. 只改自己负责的模块目录；公共文件/跨模块接口变更先在群里说明，并让受影响成员评审。
3. 小步提交，一个 PR 做一件事；描述包含：做了什么、如何验证、影响谁、截图/接口示例、未完成事项。
4. 至少一名非作者检查；GitHub Actions 的 `backend` 与 `frontend` 两个 job 均通过才合入。
5. 禁止提交：`.env`、真实密钥、数据库密码、`target/`、`node_modules/`、`dist/`、本机上传文件、IDE 私人配置。
6. 每个 PR 自测清单：从最新 main 可启动；正常流、异常输入、未登录/越权、分页边界、数据迁移从空库执行成功；更新对应文档。

本地命令：

```powershell
cd backend
.\mvnw.cmd test                 # shell profile 冒烟测试，不需要 MySQL
.\mvnw.cmd spring-boot:run      # 后端外壳，默认 8081

cd ..\frontend
npm install
npm run type-check
npm run dev                     # 5173，/api 代理至 8081
npm run build                   # 产出 dist

cd ..
.\scripts\build.cmd             # 前端进 jar，最终 backend\target\course-platform.jar
.\scripts\start.cmd -Shell      # 不连库预览
```

## 6. 临时项状态（A 已完成，其余待做）

| 临时项 | 位置 | 何时替换/由谁 |
|---|---|---|
| ~~Security 全放行、JWT 空实现~~ | `security/` | **A 已替换**：真实 JWT 校验、角色授权、401/403 |
| ~~A 的用户/班级 `_shell` 与空 Service~~ | `module/user`、`module/schoolclass` | **A 已实现**；A 的旧占位 Controller 已删除，shell profile 不加载这些 Bean |
| ~~前端登录预览、预览角色、A 的 ShellView~~ | `views/auth`、`views/user`、`views/schoolclass`、`views/admin`、`stores/auth.ts` | **A 已替换**为真实登录、注册、个人中心、班级列表/详情及管理员用户管理 |
| B/C/D 的 `*Controller._shell()` 返回 501 | `module/course` 等 | 对应负责人实现真实接口时替换 |
| B/C/D 的空 `*Service` 接口及 mapper/entity/dto `package-info` 占位 | 对应模块 | 模块出表结构后添加真实类 |
| B/C/D 前端 `*ShellView.vue` 与占位路由 | `frontend/src/views`、`router/index.ts` | 对应负责人以真实页面替换 |
| `V1__baseline.sql` 只有版本起点；A 已新增 `V20261222133000__a_user_and_class.sql` 建三张空表 | `resources/db/migration` | B、C、D 各自按时间戳添加真实迁移；A 的表结构后续变更只能新建脚本 |
| 模型/评测配置无真实密钥、无实现 | `.env.example`、`LlmClient`、`CodeRunner` | B、D 在各自模块实现时读取；.env 不入库 |

## 7. 编码前的口径确认

- 四人组与九项必做范围：课件写 5–6 人，需老师确认四人组是否可行；
- 在线评测：首期只支持一种语言。暂建议 Python 3；若老师强调“编译”，改为仅 C++14，不同时做两种；
- 管理员用户管理已按当前口径实现（不物理删除、不改角色/学号/用户名、不可停用管理员）；学生考试作答、交卷、判分与成绩可见规则；作业附件/重交/迟交；AI 提供商及密钥归属。确认结果写到各模块验收清单，再开始写真实代码。
- A 的接口、权限、数据规则、验收步骤与已知限制详见 `docs/a-module-guide.md`。
