# A 线实现与使用说明

> 负责人：成员 A  
> 范围：用户与认证、个人中心、班级与学生管理  
> 当前状态：后端、前端、迁移与测试已在本地实现；功能需以 `local` profile 连接 MySQL 运行。

## 1. 你现在拿到了什么

### 后端（`backend`）

| 能力 | 代码位置 | 说明 |
|---|---|---|
| JWT 签发/校验 | `security/jwt/JwtTokenProvider`、`security/JwtAuthenticationFilter` | HS256；密钥来自 `JWT_SECRET`，至少 32 字节；默认有效期 120 分钟，可通过 `JWT_EXPIRATION_MINUTES` 配置 |
| 安全配置 | `security/SecurityConfig` | 无状态；除登录/教师注册、Swagger、健康检查、静态页面和其他模块 `_shell` 外均需认证；401/403 统一 `ApiResponse` |
| 用户服务 | `module/user/service/impl/UserServiceImpl` | 教师注册、所有角色登录、资料读取/修改、改密、教师选项、学生账号创建 |
| 管理员用户管理 | `module/user/service/impl/AdminUserServiceImpl`、`controller/AdminUserController` | ADMIN 专用：分页检索/筛选、详情、编辑基本资料、启停、重置密码 |
| 班级服务 | `module/schoolclass/service/impl/SchoolClassServiceImpl` | 列表、过滤、创建、详情、按学号添加、移除、批量导入 |
| 导入单行事务 | `module/schoolclass/service/impl/StudentImportRowService` | 每行独立 `REQUIRES_NEW` 事务：建账号 + 入班同时成功/回滚，不影响其他行 |
| 初始管理员 | `module/user/config/AdminBootstrapRunner` | 仅当没有 ADMIN 且提供环境变量时创建；密码 BCrypt 保存，不打印明文 |
| 数据迁移 | `V20261222133000__a_user_and_class.sql` | 已建三张空表/外键/索引；后续改动只新增迁移 |

### 前端（`frontend/src`）

- `views/auth/LoginView.vue`：真实登录，保存 JWT 与用户资料，支持登录后回到原目标页；
- `views/auth/RegisterView.vue`：教师注册，校验用户名/密码/确认密码；
- `views/user/ProfileView.vue`：个人资料、修改密码；
- `views/schoolclass/SchoolClassListView.vue`：班级按年级/专业分组、筛选、创建弹窗；
- `views/schoolclass/SchoolClassDetailView.vue`：名单、按学号添加、移除、粘贴名单批量建号、逐行结果；新建学生默认初始密码为 `123456`；
- `views/admin/UserManagementView.vue`：管理员用户管理表格、筛选、详情/编辑弹窗、启用/停用、重置密码结果；
- `stores/auth.ts`、`utils/session.ts`、`api/http.ts`：真实登录态持久化、请求头自动附带 `Bearer token`、401 清理会话；
- `router/index.ts`：未登录跳转 `/login`；学生不能进入班级管理页面（后端仍独立返回 403）；
- 其他成员的 `*ShellView.vue` 仍是占位外壳，未改动。

## 2. 页面入口

| 页面 | hash 路由 | 角色 |
|---|---|---|
| 登录 | `/#/login` | 公开 |
| 教师注册 | `/#/register` | 公开 |
| 工作台/进度总览 | `/#/dashboard` | 已登录 |
| 个人中心 | `/#/modules/user` | 已登录（仅能操作自己） |
| 班级列表 | `/#/modules/schoolclass` | TEACHER、ADMIN |
| 班级详情 | `/#/modules/schoolclass/{id}` | TEACHER、ADMIN；仅 ADMIN 或本班班主任可维护名单 |
| 用户管理 | `/#/admin/users` | 仅 ADMIN；管理员登录后左侧“管理员控制台 → 用户管理” |

管理员功能：登录、个人中心、查看班级、维护任意班级名单，以及管理员控制台的用户管理（分页列表、搜索、按角色/状态筛选、查看详情、编辑姓名/邮箱/手机号、启用/停用、重置密码）。

## 3. 接口约定

所有成功响应为 `ApiResponse<T>`：`{ code: 0, message: "成功", data: ..., timestamp: ... }`。失败用 HTTP 状态 + 业务码：40000 参数、40100 未认证、40300 越权、40400 不存在、40900 冲突、50000 内部、50100 尚未实现。

### 公开接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register/teacher` | 教师注册；请求 `{username,password,realName,email?,phone?}`；返回用户安全资料，绝不返回密码哈希 |
| POST | `/api/auth/login` | `{username,password}` → `{token,tokenType:"Bearer",expiresInSeconds,user}`；错误密码与不存在账号统一提示 |
| GET | `/api/system/ping` | 公共探测 |

### 已认证接口

以下除说明外需 `Authorization: Bearer <JWT>`。

| 方法 | 路径 | 权限 | 请求/响应要点 |
|---|---|---|---|
| GET | `/api/users/me` | 任意已登录 | 当前用户安全资料 |
| PUT | `/api/users/me` | 任意已登录 | `{realName,email?,phone?}`；角色/学号/用户名不可修改；不传的可选字段保存为 null |
| PUT | `/api/users/me/password` | 任意已登录 | `{oldPassword,newPassword}`；校验旧密码、不与原密码相同；成功后前端清会话回登录 |
| GET | `/api/users/teachers` | TEACHER、ADMIN | 启用中的教师 `{id,username,realName}[]`，用于选择班主任 |
| GET | `/api/classes?grade=&major=&keyword=` | TEACHER、ADMIN | 返回 `ClassListItemResponse[]`，按年级/专业/班级名排序；含班主任姓名、实时人数 |
| POST | `/api/classes` | TEACHER、ADMIN | `{grade,major,name,headTeacherId}`；班主任必须启用中的 TEACHER；同年级同专业同名冲突 |
| GET | `/api/classes/{classId}` | TEACHER、ADMIN | `{basic,students[]}`；学生只含安全资料与加入时间 |
| POST | `/api/classes/{classId}/students` | ADMIN 或本班班主任 | `{studentNo}`；只关联已存在且启用中的学生账号 |
| DELETE | `/api/classes/{classId}/students/{studentId}` | ADMIN 或本班班主任 | 只删 `class_student` 关系，不删学生账号 |
| POST | `/api/classes/{classId}/students/import` | ADMIN 或本班班主任 | `{students:[{studentNo,realName}]}`，最多 200 行；逐行成功/失败，新建学生的默认初始密码统一为 `123456` |

### 管理员用户管理接口（仅 ADMIN）

以下接口全部位于 `/api/admin/users`，普通教师与学生调用返回 HTTP 403。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/admin/users?page=1&size=10&keyword=&role=&status=` | 分页用户列表；`keyword` 模糊匹配用户名/姓名/学号；`role=ADMIN/TEACHER/STUDENT`；`status=0/1`；`page` 最小1，`size` 范围1–100；响应 `PageResponse<AdminUserResponse>` |
| GET | `/api/admin/users/{userId}` | 用户详情安全资料，不含 passwordHash |
| PUT | `/api/admin/users/{userId}` | `{realName,email?,phone?}`；可清空邮箱/手机号；角色、学号、用户名不可改 |
| PUT | `/api/admin/users/{userId}/status` | `{status:0|1}`；停用后旧 JWT 立即失效、不能登录；再启用恢复；ADMIN 账号不可停用，避免失去管理入口 |
| POST | `/api/admin/users/{userId}/reset-password` | 将密码重置为默认密码 `123456`，响应 `{userId,username,newPassword:"123456"}` 供前端提示；旧密码立即失效，数据库只存新 BCrypt 哈希 |

用户管理不提供物理删除、批量删除、角色变更或用户名/学号修改，避免破坏班级成员、作业/考试等历史关系。管理员本人修改自己的资料/密码仍可走“个人中心”。

### 批量导入行为

- 学号格式：4–32 位字母或数字；学号同时作为新学生账号的登录用户名；
- 新学生角色固定 `STUDENT`，状态启用；**默认初始密码统一为 `123456`**，以 BCrypt 哈希保存；导入成功行仍返回 `initialPassword: "123456"` 方便前端统一展示。该默认密码很弱，学生首次登录后应尽快在个人中心修改；不得用于公网生产环境；
- 同批次/数据库中已存在的学号、用户名冲突或非法行按行失败，不影响已验证成功的其它行；
- 格式校验失败（如学号格式错误、姓名空）会使整个请求 400，不会写入任何行；
- 教师应告知学生“学号作为用户名，初始密码 `123456`”；之后可由管理员在“用户管理”中把密码重置为默认密码 `123456`。管理员重置与新建学生的默认密码保持一致；两者都是弱密码，用户登录后应尽快自行修改。

## 4. 权限与数据规则

- 角色由后端根据数据库账号 / JWT claim 判定；注册接口不能创建 ADMIN/STUDENT，导入学生不能指定角色；
- 无 token 或 token 被篡改/过期：HTTP 401，`code=40100`；前端清会话回登录页；
- STUDENT 访问教师/管理员接口：HTTP 403，`code=40300`；
- TEACHER 可查看所有班级与教师选项、创建班级；但只有被指定为该班班主任的 TEACHER 或 ADMIN 能增删/导入学生；
- 学生移除后账号仍有效，可重新加入其它/原班级；不存在物理删除学生账号的接口；
- 密码仅存 BCrypt（`$2a$`/长度 60），资料响应不含 `passwordHash`；`StudentImportSuccess.initialPassword` 返回固定默认值 `123456` 供确认，并非从数据库反查明文；
- 管理员首次创建：管理员表为空且环境变量 `BOOTSTRAP_ADMIN_USERNAME` 非空、`BOOTSTRAP_ADMIN_PASSWORD` ≥8 位才创建；已有管理员时幂等跳过；用户名被占用时只告警不覆盖。
- `/api/admin/users/**` 全部由 `@PreAuthorize("hasRole('ADMIN')")` 保护；管理员可以编辑任何用户的姓名/联系方式和重置任何用户密码，但不能停用管理员账号，也不能物理删除账号或直接改角色/学号。
- JWT 过滤器在验签成功后会回查数据库当前账号状态与角色：被管理员停用的账号即使持有未过期的旧 JWT，也立即无法访问并返回 401。

### 当前安全边界

JWT 为无状态访问令牌，未实现刷新令牌、登出黑名单或按令牌版本的整体吊销。用户/管理员修改或重置密码（重置后默认 `123456`）后，旧密码立即不能登录；但已经签发且未过期的旧 JWT 在到期前仍可能通过验签（除非账号被停用——停用通过数据库状态回查立即生效）。若课程后续要求改密后所有旧令牌立即失效，应新增令牌版本/黑名单机制。当前实现适用于课程项目，不建议直接暴露公网生产使用。

## 5. 本地启动与验收

### 5.1 必要环境变量

```text
SPRING_PROFILES_ACTIVE=local
SERVER_PORT=8081
DB_URL=jdbc:mysql://<主机>:3306/course_platform?...
DB_USERNAME=<数据库用户>
DB_PASSWORD=<数据库密码>
JWT_SECRET=<至少32字节随机串>
JWT_EXPIRATION_MINUTES=120
BOOTSTRAP_ADMIN_USERNAME=admin
BOOTSTRAP_ADMIN_PASSWORD=<至少8位的自定强密码>
BOOTSTRAP_ADMIN_NAME=系统管理员
```

以上值放项目根目录 `.env`，已 `.gitignore`。不要使用示例密码上线。

### 5.2 启动

```powershell
cd course-platform
Copy-Item .env.example .env
notepad .env
.\scripts\start.cmd -Build
```

注意：`-Shell` 为无数据库纯外壳预览，会跳过 A 的后端控制器/服务，不能用来验收登录、个人中心或班级管理。验收 A 线必须使用 `local`（默认从 `.env` 读取）。

### 5.3 验收主线

1. 浏览器打开 `http://localhost:8081`，未登录应跳转登录页；
2. 点击“教师注册”，注册教师甲、教师乙；用教师甲登录；
3. 右上角显示教师甲姓名，菜单可见“个人中心 / 班级与学生管理”；
4. 个人中心修改姓名/邮箱保存，刷新后仍在；改密后用旧密码登录失败、新密码成功；
5. 班级管理 → 创建班级，班主任选教师甲；进入详情；
6. “导入名单并批量建号”粘贴：

```text
20260001,张三
20260002,李四
20260001,重复学号
```

应显示成功 2、失败 1，成功行的初始密码均为 `123456`；名单显示 2 人。请提醒学生首次登录后立即修改默认密码。

7. 退出后用 `20260001` + 初始密码 `123456` 登录：可见工作台/个人中心，但访问 `/#/modules/schoolclass` 跳 403，直接请求 `/api/classes` 返回 403；建议立即修改密码验证改密流程；
8. 教师甲在详情中移除李四 → 李四账号仍可登录；再按学号添加 → 名单恢复；教师乙虽能查看但不能修改。
9. 管理员用 `.env` 配置的账号密码登录：左侧出现“管理员控制台 → 用户管理”，可按用户名/姓名/学号搜索、按角色/状态筛选、查看详情、编辑用户姓名/联系方式；停用某教师/学生后其已有登录立即 401 且无法重新登录；再启用后恢复；重置密码会明确提示新密码为默认 `123456`，旧密码立即失效；管理员账号行不提供停用入口。

### 5.4 自动化检查

```powershell
cd backend
.\mvnw.cmd test
cd ..\frontend
npm run type-check
npm run build
```

- `PlatformApplicationTests`：shell profile 上下文、公共 ping、未实现模块 501；
- `JwtTokenProviderTest`：签发解析、篡改、过期、弱密钥；
- 本地开发验证时另在隔离临时数据库上执行了 39 项核心 HTTP 流程检查，以及 32 项管理员用户管理专项检查：分页/边界、关键词/角色/状态筛选、非法条件400、详情404、资料编辑/清空/校验、教师与学生越权403、停用后旧JWT 401、停用登录拒绝、重新启用、管理员不可停用、重置密码旧密码失效/默认新密码 `123456` 成功、未知用户404等；并核对数据库密码哈希为 BCrypt。重置密码改为固定默认值后另行验证了教师/学生重置与登录。

## 6. 留给后续的范围

- 管理员用户管理基础功能现已补齐；如后续需要审计日志、批量导入教师、强制改密等增强功能，再作为独立故事确认范围后扩展；
- 班级详情的“关联课程列表”应读取 B 的课程接口；`course_class` 表归 B，不属于 A 当前迁移；
- 若需导入 Excel `.xlsx`，可在现有 `/students/import` 契约前加解析层；当前页面支持粘贴 `学号,姓名`，后端不依赖文件上传；
- B/C/D 可依赖 `module.user.api.UserAccountFacade` 读取用户/教师信息，不应直接写 `sys_user`；新增跨模块查询接口时请由 A 维护只读 DTO。
