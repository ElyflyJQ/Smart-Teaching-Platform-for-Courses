# 项目架构说明

## 1. 架构结论

采用 **模块化单体 + 前后端分离开发 + 单 jar 部署 + 本机 MySQL**。

```text
浏览器
  │ http://localhost:8081（静态页面 + /api/**）
  ▼
Spring Boot 3 可执行 jar
  ├─ common / config / security                   公共技术层
  ├─ module.user / schoolclass                    A
  ├─ module.course / assignment / ai              B
  ├─ module.question / exam                       C
  └─ module.knowledge / experiment / judge        D
       ├─ LlmClient ─────────► 外部模型接口（需要网络和 API Key）
       └─ CodeRunner ────────► 本地受限子进程（运行学生代码）
  │
  ▼
MySQL（本机演示 8.0；迁移同时兼容 5.7.44）
```

开发时 Vite 在 5173 提供热更新并把 `/api`、`/actuator` 代理到 8081；最终 Vue 构建产物放进 Spring Boot 的 `classpath:/static/`，由 Maven 打进一个 jar。首期不引入 Docker、微服务、Redis、消息队列、Nginx、Neo4j。

## 2. 后端分层与边界

根包：`com.courseplatform`。

| 包 | 作用 | 负责人/规则 |
|---|---|---|
| `common.api` | `ApiResponse`、`PageResponse`、`PageQuery` | 公共，不写业务 |
| `common.exception` | `ErrorCode`、`BusinessException`、`GlobalExceptionHandler` | 公共，预期错误用业务异常 |
| `config` | OpenAPI、MyBatis-Plus 分页拦截器、`judgeExecutor` | 公共技术配置 |
| `security` | JWT 签发/解析、Bearer 过滤器、Security 过滤链、401/403 JSON、Method Security | A 已实现：默认拒绝匿名访问，受控放行公共接口 |
| `module.<domain>.controller` | REST 入口、参数绑定与校验 | 各模块负责人 |
| `module.<domain>.service` | 业务逻辑、事务、归属校验，当前仅接口 | 各模块负责人 |
| `module.<domain>.mapper` | 仅访问本模块表的持久层 | 各模块负责人 |
| `module.<domain>.entity/dto/enums` | 表映射、输入输出对象、业务枚举 | 各模块负责人 |
| `module.<domain>.api` | 供其他模块读取的只读端口 | user/schoolclass/course/assignment/question/knowledge 已预留 |
| `module.ai.client` | `LlmClient` 外部模型端口 | B 实现 |
| `module.judge.runner` | `CodeRunner` 执行端口 | D 实现 |

**依赖规则：** `user ← schoolclass ← course ← assignment ← ai`，`course ← question ← exam`，`course ← knowledge`，`course ← experiment → judge`。跨模块需要数据时只依赖对方 `api` 包的接口/只读 DTO，禁止直接注入对方 Mapper 或写对方表；禁止循环依赖。

**A 线已经落地：** `user` 与 `schoolclass` 的 Controller/Service/Mapper/Entity/DTO 已是真实实现，JWT 与 BCrypt 已接入，接口与权限清单见 `docs/a-module-guide.md`。B、C、D 目前仍是 Controller `GET /api/<resource>/_shell`（501）+ 空 Service 外壳，按各自负责人的需求确认继续实现。

## 3. 九项功能到模块

| 负责人 | 模块 | 数据归属建议 | 关键依赖 |
|---|---|---|---|
| A | user | `sys_user` | 无业务依赖，为所有模块提供用户只读信息 |
| A | schoolclass | `school_class`、`class_student` | → user |
| B | course | `course`、`course_class` | → user、schoolclass |
| B | assignment | `assignment`、`assignment_class`（按需）、`assignment_submission` | → course、schoolclass、user |
| B | ai | `ai_conversation`、`ai_message` | → assignment、user；外部模型经 `LlmClient` |
| C | question | `question_type`、`question_bank`、`question` | → course、user |
| C | exam | `exam`、`exam_question`、`exam_class`，学生作答表待确认 | → question、course、schoolclass、user |
| D | knowledge | `knowledge_chapter`、`knowledge_point`、`knowledge_link` | → course、user |
| D | experiment | `experiment`、`experiment_test_case`、`experiment_submission` | → course、user、judge |
| D | judge | `judge_task` | 被 experiment 调用；不直接依赖页面业务 |

表名与字段是设计建议。当前已落地的迁移为 `V1__baseline.sql` 与 `V20261222133000__a_user_and_class.sql`：后者实际创建了 A 的 `sys_user / school_class / class_student` 三张空表。B、C、D 的表仍待各自负责人确认后以新时间戳脚本添加。

## 4. 关键机制

### 4.1 认证与权限（待 A 实现）

Spring Security + JWT，固定角色 `ADMIN / TEACHER / STUDENT`，密码用 BCrypt。当前 `SecurityConfig` 为方便预览而 `permitAll()`，并在 `JwtTokenProvider` 中只抛 `UnsupportedOperationException`，**不能用于真实环境**。A 接入时需：

1. 定义登录、教师注册、改密等接口与所需表；
2. JWT 使用环境变量密钥，签发与校验均在服务端；
3. 除登录/注册等公开接口外要求认证，管理接口按角色限制；
4. 教师只能操作自己的课程/班级，学生只能访问所在班级已发布内容，数据归属在 service 校验；
5. 前端路由守卫与 Axios 请求头接入真实 token。

### 4.2 AI 助教（待 B 实现）

浏览器 → `AiController` → `AiService` → `LlmClient` 适配层 → 外部兼容模型接口，可选 SSE 流式返回并直接写回响应体。会话和消息写入 MySQL。`AI_BASE_URL / AI_MODEL / AI_API_KEY` 只由后端环境变量读取，不出现在前端、日志或 Git。首期只做课程基线：会话、历史、菜单、按作业题目解析。

### 4.3 在线评测（待 D 实现）

`experiment` 接收提交 → 写 `experiment_submission` 与 `judge_task(PENDING)` → `judgeExecutor` 有界线程池异步执行 → 临时目录调用 `CodeRunner` → 比较输出并回写 `SUCCESS / FAILED / TIMEOUT` → 前端轮询结果。数据库状态表充当轻量任务队列，不引入 Redis/MQ。

安全约束：只允许配置的提交语言（暂只需一种，建议 Python 3 待确认）；白名单路径 + `ProcessBuilder` 参数数组，不经过 shell；限制运行时间、输出大小、并发；低权限运行、及时清理。该本地子进程方案是课程单机演示级，不等同生产级沙箱，不暴露公网；如老师要求更强隔离，仅对评测环节再评估容器。

### 4.4 知识图谱关联（待 D 与 B/C 联调）

`knowledge_link(biz_type, biz_id, knowledge_point_id)` 由 D 的 knowledge 模块统一维护。D 提供关联读写接口和前端选择器/展示组件；B 在作业、题目编辑页接入，D 在实验页接入。知识模块不依赖 B/C 的业务表，避免循环依赖。底层用 MySQL 关系表，不引入 Neo4j。

## 5. 公共 API 约定

- 前缀 `/api`，Controller 只做绑定/校验/调用 service/封装返回；
- 成功 `ApiResponse.code = 0`；错误码段：40000 参数、40100 未认证、40300 越权、40400 不存在、40900 冲突、50000 内部错误、50100 尚未实现；
- 列表统一 `PageResponse<T>{ items, total, page, size }`，分页参数见 `PageQuery`；
- 可预期错误 `throw new BusinessException(ErrorCode.XXX, "具体提示")`，由全局异常处理器映射 HTTP 状态；
- 时间字段 `LocalDateTime` + `yyyy-MM-dd HH:mm:ss`、Asia/Shanghai；数据库用 `DATETIME` 或团队确认的统一类型；
- JSON 用 DTO，不把 Entity 直接返回，不使用 `Map` 作为业务响应；
- OpenAPI 自动扫描，文档入口 `/swagger-ui/index.html`，JSON `/v3/api-docs`。

## 6. 运行 profile 与构建

| Profile | 用途 | 数据库/Flyway |
|---|---|---|
| `shell`（默认） | 首次预览底板、Swagger、其他模块占位接口、运行无库冒烟测试 | 排除 DataSource/MyBatis-Plus/Flyway，A 的控制器/服务/Mapper 不加载，不连接 MySQL，不能验收登录和班级功能 |
| `local` | 实际业务开发与本机演示 | 读取 `DB_URL/DB_USERNAME/DB_PASSWORD`，启用 Flyway 与 MyBatis-Plus |

`application.yml` 还映射 `JWT_SECRET / JWT_EXPIRATION_MINUTES / BOOTSTRAP_ADMIN_*` 环境变量，真实值只在本机 `.env`。`pom.xml` 的 `maven-resources-plugin` 在 `process-resources` 阶段将 `../frontend/dist` 复制到 jar 的 `static/`。如果前端未构建，后端仍可独立编译，仅没有前端页面。最终单机运行链：`build.ps1` → `backend/target/course-platform.jar` → `java -jar` → Spring Boot 监听 8081 + MySQL。Node 只在构建前端时需要，已有 jar 的运行不依赖 Node。
