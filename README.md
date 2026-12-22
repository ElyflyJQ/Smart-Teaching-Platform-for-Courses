# 课程智慧教学平台 · 项目骨架

> **状态：`v0.1.0-scaffold`（仅外壳，业务尚未实现）**
>
> 这是四人小组的统一 GitHub 仓库骨架。目标：四人在同一工程内按业务域纵向开发，最终由一名成员拉取 `main`，在**一台电脑**上用**一个可执行 jar + 本机 MySQL**运行完整系统。

## 1. 当前已经有什么

- Java 17 / Spring Boot 3 / Maven Wrapper 的可启动后端外壳；
- MyBatis-Plus、MySQL 驱动、Flyway、Spring Security、Springdoc、JWT 依赖与基础配置；
- 统一返回 `ApiResponse`、分页结构、错误码、业务异常与全局异常处理；
- 四个成员、九个业务模块的 Java 包结构、控制器占位、Service 接口和逐文件作用说明；
- Vue 3 + TypeScript + Vite + Element Plus + Pinia + Vue Router 的可运行前端外壳；
- 九个模块的占位入口、项目总览、登录预览页、统一侧边导航；
- Flyway 基线及 A 模块建表迁移、`.env.example`、构建/启动脚本、GitHub Actions CI 和协作文档。

**尚未实现：** 真实登录注册、JWT 校验、角色权限、任何业务 CRUD、文件上传、AI 模型调用、代码评测执行。所有业务占位接口返回 HTTP `501`，占位页面明确显示“仅外壳 · 待实现”。

## 2. 目录导航

```text
course-platform/
├─ backend/                              # Spring Boot 3 模块化单体（Java 17）
│  ├─ pom.xml                            # 依赖、版本、打包配置；自动嵌入前端 dist
│  ├─ mvnw / mvnw.cmd / .mvn/wrapper/    # Maven Wrapper，固定 Maven 3.9.12
│  └─ src/
│     ├─ main/java/com/courseplatform/
│     │  ├─ PlatformApplication.java     # 启动类，默认 shell profile
│     │  ├─ common/                      # 统一返回、分页、错误码、异常处理、探测接口
│     │  ├─ config/                      # OpenAPI、MyBatis-Plus 分页、评测线程池
│     │  ├─ security/                    # Security 外壳、JWT 占位类
│     │  └─ module/                      # 九个业务模块，按 A/B/C/D 归属
│     ├─ main/resources/
│     │  ├─ application.yml              # 公共配置，默认端口 8081
│     │  ├─ application-shell.yml        # 不连接数据库的预览模式
│     │  ├─ application-local.yml        # 本机 MySQL + Flyway 模式
│     │  ├─ db/migration/V1__baseline.sql
│     │  └─ db/migration/V20261222133000__a_user_and_class.sql   # A：用户/班级/成员关系
│     └─ test/.../PlatformApplicationTests.java
├─ frontend/                             # Vue 3 + TypeScript
│  ├─ package.json / package-lock.json
│  ├─ vite.config.ts                     # @ 别名、5173 开发端口、/api 代理到 8081
│  └─ src/
│     ├─ main.ts / App.vue               # 应用入口与根路由出口
│     ├─ api/http.ts                     # Axios 公共实例；各模块后续增加自己的 api 文件
│     ├─ components/ModuleShell.vue      # 九个模块共用的占位外壳
│     ├─ config/moduleCatalog.ts         # 功能、负责人、路径、范围元数据
│     ├─ layouts/MainLayout.vue          # 侧边菜单 + 顶栏 + 内容区
│     ├─ router/index.ts                 # hash 路由表与占位页面
│     ├─ stores/auth.ts                  # 仅界面预览的登录态，不是认证实现
│     ├─ styles/global.css               # 全局样式变量
│     └─ views/                          # 各模块独立占位页面，后续由负责人替换
├─ docs/startup-guide.md                 # 新成员从 GitHub 拉取、构建、启动与排错
├─ docs/architecture.md                  # 架构、模块边界、数据与关键流程
├─ docs/development-guide.md             # 成员如何往骨架里写自己的模块
├─ scripts/build.cmd / build.ps1         # 前端构建 → Maven 打包（.cmd 为 Windows 推荐入口）
├─ scripts/start.cmd / start.ps1         # 读取 .env 并启动可执行 jar
├─ .github/workflows/ci.yml              # 后端测试 + 前端类型检查/构建
├─ .env.example                          # 本机配置模板（复制为 .env 使用）
└─ .gitignore
```

新成员从 GitHub 拉取后的完整启动步骤、验收现象和常见问题，请直接看 **[启动说明](docs/startup-guide.md)**。更完整的技术设计与开发步骤见 [架构说明](docs/architecture.md) 和 [开发指南](docs/development-guide.md)。

## 3. 先用一分钟看到外壳

环境要求：JDK 17、Maven Wrapper（无需另装 Maven）、Node.js ≥ 20.19 与 npm；完整联调另需 MySQL（支持 5.7.44 及以上，兼容 8.0）。当前机器已验证：JDK 17.0.12、Maven 3.9.12、Node 24.12.0、npm 11.6.2；本机 MySQL 8.0.44，项目迁移在远端 MySQL 5.7.44 上也已通过 Flyway 验证。

### 从 GitHub 首次拉取：一条命令构建并启动

前提是电脑已装好 JDK 17 与 Node.js/npm，首次构建时可联网。克隆后直接执行：

```powershell
git clone <你的仓库地址> course-platform
cd course-platform
.\scripts\start.cmd -Build -Shell
```

`-Build` 会自动完成 `npm ci → npm run build → Maven 测试与打包 → 启动 jar`。首次可能需要几分钟；看到 `Started PlatformApplication` 后，用浏览器打开 <http://localhost:8081>。**更完整的新成员启动说明见 [docs/startup-guide.md](docs/startup-guide.md)**，包括环境检查、后续免构建启动、停止方式与常见错误排查。

### 只看后端外壳（不需要 MySQL）

```powershell
cd course-platform\backend
.\mvnw.cmd spring-boot:run
```

不设置 profile 时默认使用 `shell`，不会加载数据源或 Flyway。可访问：

| 地址 | 说明 |
|---|---|
| <http://localhost:8081/swagger-ui/index.html> | Swagger 接口文档，九个占位分组 |
| <http://localhost:8081/api/system/ping> | 公共探测，返回 `code=0`、`status=UP` |
| <http://localhost:8081/api/assignments/_shell> | 示例占位接口，返回 HTTP 501、`code=50100` |
| <http://localhost:8081/actuator/health> | 健康检查 |

也可以先执行 `.\mvnw.cmd test`，运行 3 个不依赖 MySQL 的冒烟测试。

### 只看前端外壳

```powershell
cd course-platform\frontend
npm install
npm run dev
```

打开 <http://localhost:5173>。登录页为预览入口，选择任意角色只影响界面显示，不会登录后端。按 `Ctrl+C` 停止。

## 4. 最终单机运行方式

### 4.1 构建

```powershell
cd course-platform
.\scripts\build.cmd
```

脚本依次执行 `npm ci → npm run build → mvnw clean package`。Maven 会把 `frontend/dist` 复制到 `backend/target/classes/static`，最终产物为：

```text
backend\target\course-platform.jar
```

生成物和依赖缓存已被 `.gitignore` 忽略，不提交 GitHub。

### 4.2 启动

```powershell
# 无数据库，快速预览外壳（页面 + Swagger + 占位接口）
.\scripts\start.cmd -Shell

# 本机完整模式：先复制配置模板并填写自己的本机值
Copy-Item .env.example .env
notepad .env
.\scripts\start.cmd
```

`start.ps1` 只把 `.env` 读入当前进程，不会改写系统环境变量，也不会打印密钥。若目标是全新电脑且 jar 尚未构建，可先运行 `.\scripts\start.cmd -Build -Shell`。`.cmd` 入口用 `-ExecutionPolicy Bypass` 仅放行本次脚本进程；如果系统允许本地 .ps1，也可以直接运行对应 `.ps1`。

**本机 MySQL 初次准备（由数据库管理员或你自己执行，不要写进仓库）：**

```sql
CREATE DATABASE course_platform
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'course_app'@'localhost' IDENTIFIED BY '替换成你的强密码';
GRANT ALL PRIVILEGES ON course_platform.* TO 'course_app'@'localhost';
```

把同一密码写入本机 `.env` 的 `DB_PASSWORD`。`.env.example` 中 `SPRING_PROFILES_ACTIVE=local` 时才会连接 MySQL、执行 Flyway。当前迁移包含 `V1__baseline.sql` 版本起点和 `V20261222133000__a_user_and_class.sql`：后者只创建 A 模块的 `sys_user / school_class / class_student` 三张空表及外键，其他业务表由 B、C、D 后续添加；认证与业务功能仍待实现。

启动后访问 <http://localhost:8081>（hash 路由，如 `/#/dashboard`）。AI 助教是唯一依赖公网/模型密钥的部分，其他模块不依赖外部模型。

## 5. 分工与代码归属

| 成员 | 后端目录 `module/...` | 前端 `views/...` | 主责模块 | 核心闭环 |
|---|---|---|---|---|
| A | `user`、`schoolclass` | `user`、`schoolclass` | 用户与认证；班级和学生 | 注册登录 → 建班 → 导入/添加学生 → 权限 |
| B | `course`、`assignment`、`ai` | `course`、`assignment`、`ai` | 课程；作业；AI 助教 | 建课 → 发布作业 → 提交批改 → AI 按题解析 |
| C | `question`、`exam` | `question`、`exam` | 题型和题库；考试 | 题型/题库 → 录题 → 组卷建考 → 结果分析 |
| D | `knowledge`、`experiment`、`judge` | `knowledge`、`experiment` | 知识图谱；实验与在线评测 | 知识点 → 关联 → 学生写代码 → 本地评测 |

每个 `module/<域名>/package-info.java` 写明该模块范围、数据归属、依赖约定；每个 Controller/Service 顶部注释写明负责人、职责和 TODO。公共骨架建议由 A 主搭建并计入其公共基建工作量。

## 6. 当前实测结论

- **后端：** 91 个主体 Java 源文件 + 1 个测试类可编译；`mvn test` 通过 3 个冒烟测试；`mvn package` 生成可执行 jar；
- **前端：** `vue-tsc --noEmit` 类型检查通过，`vite build` 生成 `dist`；
- **整合：** frontend/dist 共 24 个文件被复制进 jar；实际启动后 `/` 返回外壳 HTML，Swagger、健康检查、公共探测接口均正常，业务占位接口按设计返回 501；
- **数据库：** A 模块迁移已在远端 MySQL 5.7.44 的 `course_platform` 库中由 `local` profile + Flyway 成功应用；三张 A 业务表均为空，Flyway 历史记录两份迁移均为成功；
- **默认端口：** 8081（本机 8080 已被占用）；Vite 开发端口 5173。

## 7. 协作底线

1. `main` 始终保持可构建、可启动；每人从最新 `main` 开 `feat/<成员>-<模块>` 分支，小步 PR，至少一人 Review + CI 通过。
2. 不直接修改别人的 `module`、`views` 或 `api` 业务文件；跨模块只调用对方 `api` 包暴露的只读接口。
3. 表结构由各模块负责人写新的 Flyway 时间戳脚本；不手改已合并脚本，不手工改数据库作为最终来源。
4. `.env`、密码、模型密钥、`target`、`node_modules`、`dist` 等不入库。
5. 业务未实现前不得把占位响应伪装成真实数据；当前 Security 放行与 JWT 占位类必须在 A 接入认证时替换。

开始编码前仍需向老师确认：四人组是否符合分组要求；在线评测首期只支持 Python 3 还是只支持 C++14；管理员功能边界；学生考试作答、交卷、判分细节。以上不阻止搭建外壳和静态页面。
