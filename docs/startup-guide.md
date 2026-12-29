# 从 GitHub 拉取并启动项目

> 适用版本：`v0.2.0-A`  
> A 线（教师注册/登录、JWT、个人中心、班级与学生管理）已实现；B、C、D 仍为占位外壳。  
> 系统：Windows 10/11（PowerShell 或 CMD）

## 1. 选择正确的运行模式

| 模式 | 用途 | MySQL | A 线真实功能 |
|---|---|---|---|
| **local（默认推荐）** | 验收登录、个人中心、班级/学生管理 | 需要 | 可用 |
| `-Shell` | 只看占位底板、Swagger、其他成员 501 接口，或无库 CI 冒烟 | 不需要 | **不加载**（登录接口不可用） |

需要使用 A 线功能时按下面的 local 流程；只想看纯外壳才用 `-Shell`。

## 2. 首次启动前检查

```powershell
git --version
java -version
node -v
npm -v
```

| 工具 | 要求 | 用途 |
|---|---|---|
| Git | 较新版本 | 拉取仓库（也可下载 ZIP） |
| JDK | 17 LTS（验证 17.0.12） | 编译、测试、运行 |
| Node/npm | Node ≥ 20.19（验证 24.12.0 / npm 11.6.2） | 仅构建 Vue 前端 |
| Maven | 无需单独安装 | Wrapper 固定 3.9.12，首次下载依赖需网络 |
| MySQL | 5.7.44 或 8.0（两者均验证） | local 真实业务与 Flyway |
| Docker、AI Key | 本阶段不需要 | AI/在线评测未实现 |

## 3. 首次拉取、配置、构建并启动

```powershell
git clone <仓库地址> course-platform
cd course-platform
Copy-Item .env.example .env
notepad .env
```

编辑 `.env`（已被 `.gitignore` 忽略）：

```dotenv
SPRING_PROFILES_ACTIVE=local
SERVER_PORT=8081
DB_URL=jdbc:mysql://<主机>:3306/course_platform?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
DB_USERNAME=<数据库用户名>
DB_PASSWORD=<数据库密码>
JWT_SECRET=<至少32字节的随机串>
JWT_EXPIRATION_MINUTES=120
BOOTSTRAP_ADMIN_USERNAME=admin
BOOTSTRAP_ADMIN_PASSWORD=<至少8位、自行设定的管理员密码>
BOOTSTRAP_ADMIN_NAME=系统管理员
```

- 数据库需提前创建，字符集 `utf8mb4`、排序规则 `utf8mb4_unicode_ci`；
- 数据库账号需要对 `course_platform` 有建表/读写/索引/外键权限，供 Flyway 首次迁移；
- `BOOTSTRAP_ADMIN_*` 只在库里还没有 ADMIN 时创建一次；已有管理员时自动跳过；密码为空/不足8位只会告警跳过，不会打印密码；
- 不要沿用示例里的 JWT 密钥或管理员密码，不要把 `.env` 发到群里或提交 Git。

然后执行一条命令构建并启动：

```powershell
.\scripts\start.cmd -Build
```

它会依次执行 `npm ci → npm run build → Maven 测试/打包（前端嵌入 jar）→ 以 local profile 启动 jar`。首次需要联网下载依赖，可能几分钟；看到 `Started PlatformApplication` 即成功。保持终端打开，`Ctrl+C` 停止。

也可以分两步：

```powershell
.\scripts\build.cmd
.\scripts\start.cmd
```

不经过 `.env` 直接运行 jar 也可临时传环境变量，但 `start.cmd` 会自动读取项目根目录 `.env`。

## 4. 打开前端验收 A 线

浏览器打开 **<http://localhost:8081>**，未登录会跳到 `/#/login`。

1. 点“教师注册”，创建一个教师账号（用户名 4–50 位字母/数字/下划线，密码 6–64 位），注册成功会回登录页；
2. 登录教师 → 进入工作台，右上角显示真实姓名与角色，左侧可见“个人中心”“班级与学生管理”；
3. “个人中心”可改姓名/邮箱/手机号；修改密码需旧密码，成功后会清本地会话回登录页；
4. 进入“班级与学生管理” → “创建班级”，选择自己作为班主任 → 自动进入班级详情；
5. 点击“导入名单并批量建号”，按每行 `学号,姓名` 粘贴，例如：

```text
20260001,张三
20260002,李四
20260001,重复学号
```

   预期成功 2 行、失败 1 行；新建学生账号的**默认初始密码统一为 `123456`**。该密码很弱，请提醒学生首次登录后立即在个人中心修改。
6. 退出登录，用学号 `20260001` 和初始密码 `123456` 登录学生账号：可见工作台和个人中心；访问班级管理会到 403 页，接口返回 HTTP 403；
7. 教师账号回到班级详情：可按学号添加已有学生、移除学生（只解除班级关系，账号仍能登录）、再次添加；导入名单可继续使用；
8. 管理员使用 `.env` 配置的管理员账号登录，可查看全部班级并维护名单；左侧“管理员控制台 → 用户管理”可以搜索/筛选全部用户、查看详情、编辑姓名与联系方式、启用/停用账号、重置密码。停用账号后该用户已有登录立即失效；管理员账号不可停用。

其他接口验收：

| 请求 | 预期 |
|---|---|
| GET <http://localhost:8081/api/system/ping> | 200，`code=0`，`stage=scaffold` |
| GET <http://localhost:8081/api/users/me> 无 token | 401，`code=40100` |
| GET <http://localhost:8081/api/users/me> 带 `Authorization: Bearer <JWT>` | 200，当前用户安全资料（无密码哈希） |
| GET <http://localhost:8081/api/assignments/_shell> | 501，其他模块占位仍可用 |
| <http://localhost:8081/swagger-ui/index.html> | Swagger UI；local 下可见认证/班级接口 |
| <http://localhost:8081/actuator/health> | `{"status":"UP"}` |

更完整接口、权限矩阵和验收清单见 [A 线实现与使用说明](a-module-guide.md)。

## 5. 之后再次启动

已构建且代码未变：

```powershell
.\scripts\start.cmd
```

拉了新代码或前端/后端改动：

```powershell
.\scripts\start.cmd -Build
```

只查看无库外壳（A 登录不可用）：

```powershell
.\scripts\start.cmd -Build -Shell
```

首次或依赖未变时 `-Build` 会跑 `npm ci`；本地依赖已装好、只改了后端时可用 `.\scripts\build.cmd -SkipInstall` 后 `.\scripts\start.cmd`。

## 6. 前端开发模式

准备 `.env` 后，终端 1 启动带数据库的后端：

```powershell
cd course-platform\backend
.\mvnw.cmd spring-boot:run
```

终端 2：

```powershell
cd course-platform\frontend
npm install
npm run dev
```

访问 <http://localhost:5173>，Vite 将 `/api`、`/actuator` 代理到 8081。该模式同样需要 local profile/数据库；最终验收仍用打包后的 8081。

## 7. 常见问题

- **登录页请求失败/404**：多半是用了 `-Shell`。改用 `.\scripts\start.cmd -Build` 并确认 `.env` 的 `SPRING_PROFILES_ACTIVE=local`。
- **启动时报数据库连接失败**：检查安全组/防火墙能连接 `<主机>:3306`、账号密码、库是否存在、账号权限；MySQL 5.7 需允许 `allowPublicKeyRetrieval=true`（示例 URL 已含）。
- **Flyway 报表已存在**：不能把手工建过业务表的库伪装成空库；本仓库迁移已由 Flyway 管理，使用专用库或按 Flyway 规范迁移。
- **`JWT_SECRET` 未配置或太短**：至少32字节随机串，只在 `.env`；不提交。
- **已存在管理员，我的 `BOOTSTRAP_ADMIN_*` 没有生效**：这是幂等设计，只有库中没有 ADMIN 才创建。
- **`JAR not found`**：首次用 `start.cmd -Build`，或先 `build.cmd`。`-Build` 重新构建，`-SkipInstall` 仅跳过 npm ci。
- **找不到 java/node/npm**：安装 JDK17/Node 后重开终端；已有 jar 运行不需要 Node。
- **8081 被占用**：关闭自己启动的旧 Java 进程，或在 `.env` 改 `SERVER_PORT=8082` 后访问对应端口。
- **PowerShell 禁止运行 `.ps1`**：使用 `.cmd` 包装脚本，它只为本次进程传 `-ExecutionPolicy Bypass`。
- **npm/Maven 下载失败**：检查网络/代理后重试；保留 `package-lock.json`、`mvnw.cmd`、`.mvn/wrapper/maven-wrapper.properties`。
- **页面空白/旧样式**：确认访问 8081、强制刷新；用 `-Build` 重新构建，确认日志无异常。

## 8. 上传仓库前

- 不提交 `.env`、真实密码/JWT 密钥、`backend/target`、`frontend/node_modules`、`frontend/dist`、测试数据库文件；
- 至少一名成员在另一台电脑按第 2–4 节用临时/自有空库完成一次从克隆到登录的验收；
- 初始管理员密码通过线下安全渠道告知管理员，不写 README/Issue/提交信息；
- 新成员用 `.env` 本机配置，不要求仓库共享任何真实数据库凭据。
