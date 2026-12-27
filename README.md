# 课程智慧教学平台

> **当前版本：`v0.2.0-A` —— A 线（用户认证、个人中心、班级与学生管理）已接入真实业务；B、C、D 模块仍为外壳。**
>
> 四人小组的统一 GitHub 仓库：在同一 Spring Boot 模块化单体中纵向负责，最终由一名成员拉取 `main`，在一台电脑上用 **一个可执行 jar + MySQL** 运行完整系统。

## 1. 现在能用的功能

### A｜平台基础、用户与认证（已完成本地实现）

- 教师自助注册；教师、学生、管理员统一登录，JWT 无状态认证，BCrypt 密码哈希；
- Spring Security 角色权限：`ADMIN / TEACHER / STUDENT`，无令牌 401、越权 403；
- 个人中心：查看资料、修改姓名/邮箱/手机号、校验旧密码后修改密码；
- 班级管理：列表按年级/专业分组展示、关键词/年级/专业筛选、创建班级并关联教师；
- 班级详情与名单：按学号添加已有学生、移除学生（不删除账号）；
- 批量导入名单：逐行独立事务创建学生账号并加入班级，返回每行成功/失败结果；**新建学生账号默认初始密码统一为 `123456`**，学生首次登录后应尽快修改；
- 管理员首次启动引导：环境变量配置用户名/密码，仅当数据库无管理员时创建；
- **管理员用户管理**：分页列表、按用户名/姓名/学号搜索、按角色/状态筛选、查看详情、编辑姓名/邮箱/手机号、启用/停用账号、重置密码为默认密码 `123456`；
- 账号停用后旧 JWT 立即失效；管理员账号不可被停用，不提供物理删除、角色/学号/用户名修改；
- 对应 Vue 真实页面：登录、教师注册、工作台、个人中心、班级列表/详情/导入弹窗；路由守卫和 HTTP 层自动附带 JWT。

### 仍然只是外壳的部分

- B：课程管理、作业管理、AI 助教；
- C：题型和题库管理、考试管理；
- D：知识图谱、实验与在线评测；
- 所有图片/附件上传、AI 模型调用、代码评测执行尚未实现；其它模块占位接口仍返回 501。

详细角色功能、接口和验证记录见 **[A 模块使用与实现说明](docs/a-module-guide.md)**。

## 2. 目录导航

```text
course-platform/
├─ backend/                              # Spring Boot 3 模块化单体（Java 17）
│  ├─ pom.xml                            # 依赖、打包；自动嵌入 frontend/dist
│  ├─ mvnw / mvnw.cmd / .mvn/wrapper/    # Maven Wrapper 3.9.12
│  └─ src/
│     ├─ main/java/com/courseplatform/
│     │  ├─ PlatformApplication.java     # 启动类，默认 shell profile
│     │  ├─ common/                      # ApiResponse、分页、错误码、统一异常、ping
│     │  ├─ config/                      # OpenAPI、MyBatis-Plus 分页、judgeExecutor
│     │  ├─ security/                    # JWT provider、认证过滤器、Spring Security 配置、账号状态回查
│     │  └─ module/
│     │     ├─ user/                     # A：已实现账号/认证/个人资料
│     │     ├─ schoolclass/              # A：已实现班级/名单/批量导入
│     │     └─ course/ assignment/ ai/ question/ exam/ knowledge/ experiment/ judge/  # B/C/D 外壳
│     ├─ main/resources/
│     │  ├─ application.yml              # 公共配置 + JWT/初始管理员环境变量映射
│     │  ├─ application-shell.yml        # 不连接数据库的纯外壳预览
│     │  ├─ application-local.yml        # MySQL + Flyway 实际业务
│     │  ├─ db/migration/V1__baseline.sql
│     │  └─ db/migration/V20261222133000__a_user_and_class.sql
│     └─ test/...                        # shell 冒烟测试 + JWT 工具单元测试
├─ frontend/
│  ├─ package.json / package-lock.json
│  ├─ vite.config.ts                     # @ 别名、端口 5173、/api 与 /actuator 代理
│  └─ src/
│     ├─ api/http.ts                     # Axios、JWT 头、响应解包、401 处理
│     ├─ api/auth.ts / user.ts / schoolclass.ts / admin.ts
│     ├─ stores/auth.ts                  # 真实 token 与用户资料，存 localStorage
│     ├─ utils/session.ts / format.ts
│     ├─ router/index.ts                 # 登录/角色守卫、A 真实页面 + 其他占位
│     ├─ layouts/MainLayout.vue          # 按角色显示菜单、当前用户、退出登录
│     └─ views/
│        ├─ auth/LoginView.vue / RegisterView.vue
│        ├─ user/ProfileView.vue
│        ├─ schoolclass/SchoolClassListView.vue / SchoolClassDetailView.vue
│        ├─ admin/UserManagementView.vue
│        └─ 其他模块的 *ShellView.vue
├─ docs/a-module-guide.md                # A 线交付、接口、运行与验收说明
├─ docs/startup-guide.md                 # 新成员从 GitHub 拉取、配置、启动与排错
├─ docs/architecture.md                  # 整体架构与模块边界
├─ docs/development-guide.md             # 成员开发约定
├─ scripts/build.cmd / build.ps1         # 前端构建 → Maven 打包
├─ scripts/start.cmd / start.ps1         # 读取 .env 并启动在线业务
├─ .github/workflows/ci.yml              # 后端测试 + 前端类型检查/构建
├─ .env.example                          # 本机配置模板（复制为 .env，切勿提交）
└─ .gitignore
```

## 3. 运行方式

环境要求：JDK 17、Node.js ≥ 20.19 与 npm、MySQL（5.7.44 与 8.0 均验证过）；首次构建可联网，Maven 由 Wrapper 自动下载。

### 3.1 真正使用 A 线功能（local profile）

1. 准备数据库（已有可访问的 MySQL 库可跳过）：

```sql
CREATE DATABASE course_platform
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. 在 `course-platform` 根目录复制配置并编辑自己的值：

```powershell
Copy-Item .env.example .env
notepad .env
```

至少填写 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`。`BOOTSTRAP_ADMIN_USERNAME` / `BOOTSTRAP_ADMIN_PASSWORD` 用于首次无人管理账号时创建初始管理员；不需要管理员可留空。**`.env` 已被忽略，不能提交或写进文档。**

3. 构建并启动：

```powershell
.\scripts\start.cmd -Build
```

4. 打开 <http://localhost:8081>。首次使用先点“教师注册”创建教师账号，再登录。学生账号由教师进入班级详情后点击“导入名单并批量建号”生成；管理员使用 `.env` 中配置的初始管理员账号登录，登录后左侧会出现 **管理员控制台 → 用户管理**。

应用以 `local` profile 启动时自动执行 Flyway：`V1__baseline.sql` + `V20261222133000__a_user_and_class.sql`，创建 `sys_user / school_class / class_student`。

### 3.2 只看外壳（shell profile，不连接数据库）

```powershell
.\scripts\start.cmd -Build -Shell
```

`shell` 不加载数据源、Mapper、A 的控制器/服务，只提供静态页面底板、Swagger 基础文档与其他成员的 501 占位；此时登录/注册接口不可用，不能用于验收 A 线。

### 3.3 前端开发模式

后端终端（使用 local profile 或配置好 `.env` 后启动）运行在 8081；另开终端：

```powershell
cd course-platform\frontend
npm install
npm run dev
```

访问 <http://localhost:5173>，Vite 会把 `/api`、`/actuator` 代理到 8081。首次从 GitHub 拉取、免手动安装的完整步骤见 **[启动说明](docs/startup-guide.md)**。

## 4. 分工与归属

| 成员 | 后端模块 | 前端 views | 状态 |
|---|---|---|---|
| **A** | `user`、`schoolclass`、security 基础 | `auth`、`user`、`schoolclass` | **已实现真实业务** |
| B | `course`、`assignment`、`ai` | 对应 views | 外壳，待实现 |
| C | `question`、`exam` | 对应 views | 外壳，待实现 |
| D | `knowledge`、`experiment`、`judge` | 对应 views | 外壳，待实现 |

接口、权限矩阵与 A 线逐项验收清单见 [A 模块说明](docs/a-module-guide.md)。其他成员按 [开发指南](docs/development-guide.md) 使用已就绪的 `UserAccountFacade` 等公共能力，不直接访问 A 的表。

## 5. 测试与验证

```powershell
cd backend
.\mvnw.cmd test          # 3 个 shell 上下文/HTTP 冒烟 + 4 个 JWT 单元测试
cd ..\frontend
npm run type-check
npm run build
```

- 后端：124 个主体 Java 文件、2 个测试类构成当前模块化单体；`mvn test`、`mvn package` 可执行；
- JWT：签发/解析、篡改拒绝、过期拒绝、弱密钥拒绝均有单元测试；
- 前端：`vue-tsc --noEmit` 与 Vite 生产构建通过；
- A 线接口：已在隔离的临时 MySQL 测试库上实际验证 39 项核心 HTTP 检查 + 32 项管理员用户管理专项检查（分页/搜索/筛选、资料编辑、停用后旧 JWT 立即 401、重新启用、重置密码、越权 403、管理员不可停用等），并核对数据库密码全部为 BCrypt 哈希；
- 本机预览与验证所用测试数据/测试库不提交、不属于交付；正式库结构只由 Flyway 迁移产生。

## 6. 协作底线

1. `main` 保持可构建可启动；A 线在自己的功能分支提交 PR，CI 绿灯、至少另一人 Review 后合入。
2. 不直接改别人模块的 Mapper/表；B、C、D 需要账号/班级信息时调用 `module.user.api.UserAccountFacade` 或后续只读接口。
3. 数据库变更只新增 Flyway 时间戳迁移，不改已合并脚本；A 的三张表/外键以迁移文件为准。
4. `.env`、真实密码/密钥、数据库文件、`target`、`node_modules`、`dist` 均不提交。
5. 在线评测语言、考试作答/判分口径、审计日志等增强项仍需按 [开发指南](docs/development-guide.md) 向老师确认，不由个人擅自扩展。
