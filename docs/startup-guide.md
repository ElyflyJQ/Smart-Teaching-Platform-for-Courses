# 从 GitHub 拉取并启动项目

> 适用版本：`v0.1.0-scaffold`（当前只有项目外壳，业务功能尚未实现）  
> 适用系统：Windows 10/11，使用 PowerShell 或“命令提示符”  
> 读者：第一次拿到仓库地址、准备在自己电脑上启动项目的成员

## 1. 先说清楚：现在启动后能看到什么

当前仓库只有统一骨架。按本文启动后，可以打开：

- 项目外壳前端：登录预览页、项目总览、九个模块的占位页面；
- Swagger 接口文档：九个模块的占位接口分组；
- 健康检查与公共探测接口。

所有业务占位接口按设计返回 HTTP `501`，页面也标明“仅外壳 · 待实现”。**启动成功不等于业务功能已经完成。**

外壳预览使用 `shell` profile：**不需要 MySQL、数据库密码、AI Key、Docker，也不需要先安装 Maven**。首次构建需要 JDK 17、Node.js/npm 和网络；构建完成后，运行 jar 本身只需要 JDK。

## 2. 首次启动前检查环境

在 PowerShell 中执行：

```powershell
git --version
java -version
node -v
npm -v
```

应满足：

| 工具 | 最低建议 | 用途 |
|---|---|---|
| Git | 任意较新版本 | 拉取仓库；也可直接下载 GitHub ZIP 代替 |
| JDK | **17 LTS**（当前验证版本 17.0.12） | 编译、测试、运行 Spring Boot |
| Node.js / npm | **Node ≥ 20.19**（当前验证版本 24.12.0 / npm 11.6.2） | 仅构建 Vue 前端 |
| 网络 | 首次可用 | `npm ci` 与 Maven Wrapper 下载依赖 |
| Maven | **无需单独安装** | 仓库自带 Maven Wrapper，固定 Maven 3.9.12 |
| MySQL、Docker、API Key | 外壳预览不需要 | 当前 `-Shell` 模式不连接数据库或模型 |

若 `java`、`node` 或 `npm` 提示找不到，请先安装对应软件并重新打开终端，确认它们已加入 PATH。仓库在 `D:\Git`、`D:\Node`、`D:\jdk17` 的这台电脑上已验证可用；其他电脑不要求相同安装盘符。

## 3. 从 GitHub 首次拉取并启动

在希望放项目的目录打开 PowerShell，依次执行：

```powershell
git clone <你的仓库地址> course-platform
cd course-platform
.\scripts\start.cmd -Build -Shell
```

> 把 `<你的仓库地址>` 换成四位组员实际使用的 GitHub 仓库地址。如果仓库名已经是 `course-platform`，`git clone` 后直接 `cd course-platform`。也可以从 GitHub 下载 ZIP，解压后进入包含 `README.md` 的 `course-platform` 目录。

这一条 `start.cmd -Build -Shell` 按顺序完成：

1. 前端目录执行 `npm ci`，按 `package-lock.json` 安装依赖；
2. 执行 `npm run build`，把 Vue 项目构建到 `frontend/dist`；
3. 后端通过 `mvnw.cmd` 下载并使用 Maven 3.9.12，运行后端测试，并把前端产物打进 `backend/target/course-platform.jar`；
4. 以 `shell` profile 启动 jar，监听 `http://localhost:8081`。

**首次需要联网下载依赖，通常需要几分钟。** 看到日志出现 `Tomcat started on port 8081` 和 `Started PlatformApplication` 即表示启动成功。终端窗口要一直开着，关闭窗口或按 `Ctrl+C` 会停止项目。

本仓库根目录没有 `package.json`，因此命令必须在 `course-platform` 根目录执行，不要进入 `frontend` 后再执行 `start.cmd`。`.cmd` 入口会自动用一次性的 PowerShell 执行策略豁免调用脚本，不需要修改系统执行策略。

## 4. 打开前端并确认运行成功

启动后在浏览器打开：

**<http://localhost:8081>**

应当看到深蓝色的侧边栏、“骨架已就位，业务留给每个负责人。”总览以及九张模块占位卡片。可以检查：

| 操作 | 期望结果 |
|---|---|
| 打开 <http://localhost:8081/> | 显示项目外壳总览（如未自动跳转，访问 <http://localhost:8081/#/dashboard>） |
| 点击左侧“作业管理” | 显示“仅外壳 · 待实现”、计划范围与开发接入约定 |
| 右上角“退出预览” | 回到登录预览页；三种角色只切换界面显示，不做真实验证 |
| 打开 <http://localhost:8081/swagger-ui/index.html> | 显示“课程智慧教学平台 API”的 Swagger 页面 |
| 打开 <http://localhost:8081/api/system/ping> | 返回 JSON：`code=0`、`status=UP`、`stage=scaffold` |
| 打开 <http://localhost:8081/api/assignments/_shell> | 返回 HTTP 501、`code=50100`，这是预期的“尚未实现”占位 |
| 打开 <http://localhost:8081/actuator/health> | 返回 `{"status":"UP"}` |

前端采用 hash 路由，所以 `/#/dashboard`、`/#/modules/assignment` 这种 `#` 后的部分是正常的。不要访问 `5173` 来验收打包后的 jar；`5173` 是下面可选的前端开发服务器端口。

## 5. 之后再次启动（已经构建过）

如果 `backend\target\course-platform.jar` 已存在且代码没有变化，不需要重新构建：

```powershell
cd course-platform
.\scripts\start.cmd -Shell
```

如果拉了新代码、前端或后端有改动，再执行一次构建并启动：

```powershell
.\scripts\start.cmd -Build -Shell
```

或分两步：

```powershell
.\scripts\build.cmd
.\scripts\start.cmd -Shell
```

也可以不用启动脚本，直接运行可执行 jar：

```powershell
java -jar .\backend\target\course-platform.jar --spring.profiles.active=shell
```

以上仍是前端外壳预览。`-Build` 会重新执行 `npm ci`，在首次或依赖未变时可能稍慢；依赖已安装时可运行 `.\scripts\build.cmd -SkipInstall` 跳过安装，再执行 `.\scripts\start.cmd -Shell`。

## 6. 前端开发时的启动方式（可选）

如果要修改 Vue 页面并看热更新，需要同时启动后端与 Vite：

终端 1：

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

浏览器打开 <http://localhost:5173>。Vite 会把 `/api` 与 `/actuator` 请求代理到本机 `8081`。这只是开发模式；给其他成员验收“拉下来一条命令启动”时使用前面的 `.\scripts\start.cmd -Build -Shell` 和 `8081` 即可。

## 7. 常见问题

### 7.1 提示 `JAR not found`

说明当前电脑还没有构建产物，或使用了 `-Shell` 但没有加 `-Build`。执行：

```powershell
.\scripts\start.cmd -Build -Shell
```

### 7.2 提示找不到 `java`、`node` 或 `npm`

安装 JDK 17 与 Node.js（带 npm），重新打开终端后执行第 2 节的版本检查。只是启动已经打好的 jar 时不需要 Node；但首次从源码构建需要 Node/npm。

### 7.3 提示 `8081` 端口被占用

先确认是否已经有一个本项目预览窗口正在运行，直接访问 <http://localhost:8081> 即可。若确实是别的程序占用，可临时换端口：

```powershell
$env:SERVER_PORT = '8082'
.\scripts\start.cmd -Shell
```

然后访问 `http://localhost:8082`。也可以先查找并只关闭自己启动的旧 Java 进程，不要结束不认识的系统进程。

### 7.4 PowerShell 提示脚本“未签名，无法运行”

不要直接运行 `.ps1`，改用配套的 `.cmd`：

```powershell
.\scripts\start.cmd -Shell
```

`.cmd` 只在本次 PowerShell 子进程中绕过执行策略，并不修改 Windows 的全局策略。

### 7.5 `npm ci` 或 Maven 下载依赖失败

首次构建必须能访问 npm 源与 Maven 源。检查网络/代理后重试；不要删掉仓库中的 `package-lock.json`、`mvnw.cmd` 或 `.mvn/wrapper/maven-wrapper.properties`，也不要提交 `node_modules` 作为解决办法。GitHub Actions 的 CI 也会执行同样的依赖安装与构建检查。

### 7.6 页面空白或显示旧样式

确认访问的是打包后的 <http://localhost:8081>，等待日志出现 `Started PlatformApplication` 后按 `Ctrl+F5` 强制刷新。仍异常时查看终端报错，并确认 `frontend/dist/index.html` 已被打进 jar（正常首次启动用 `-Build` 会自动完成）。

## 8. 后续进入完整业务开发后的启动方式

当前 `local` 配置已经准备好。迁移目前包含 `V1__baseline.sql` 版本起点和 A 的 `V20261222133000__a_user_and_class.sql`；后者只创建 `sys_user / school_class / class_student` 三张空表及外键。**没有可用的真实登录或业务功能，B、C、D 的业务表也尚未创建。** 仅查看外壳时仍建议使用 `-Shell`。

当成员开始落表并实现业务后，本机完整模式预计为：

```powershell
cd course-platform
Copy-Item .env.example .env
notepad .env          # 填本机 DB_USERNAME、DB_PASSWORD、JWT_SECRET、AI Key 等
.\scripts\start.cmd -Build
```

此模式需要可访问的 MySQL（已验证 5.7.44，兼容 8.0）；`.env` 只留在本机且已被 `.gitignore` 忽略。应用以 `local` profile 启动时由 Flyway 自动执行仓库中的迁移脚本。不要把 `.env`、密钥或本机数据库文件上传 GitHub。

## 9. 上传仓库的人最后检查一遍

在 `course-platform` 根目录执行：

```powershell
git status --short
git add .
git commit -m "chore: initialize course platform scaffold"
git push -u origin main
```

推送前确认：

- 已包含 `README.md`、`docs/`、`scripts/build.cmd`、`scripts/build.ps1`、`scripts/start.cmd`、`scripts/start.ps1`、`backend/mvnw.cmd`、`backend/mvnw`、`backend/.mvn/wrapper/maven-wrapper.properties`、`frontend/package-lock.json`；
- `.env`、真实密钥、`backend/target/`、`frontend/node_modules/`、`frontend/dist/` 没有进入提交；
- 新建仓库为私有仓库，四位成员已加入协作者；首次推送设置好远端地址；
- 最好请另一名成员在自己的电脑上按本文第 2–4 节实际拉取一次，确认“环境检查 → 一条命令构建并启动 → 页面可访问”完整通过。

现有仓库 `.gitignore` 已忽略 jar 等构建结果，所以远端只有源码；其他成员必须使用 `-Build` 首次构建，不能只执行 `start.cmd -Shell`。如果希望他们连 Node 构建都省掉，可由上传者在 GitHub Releases 附件提供构建好的 jar；当前推荐且已写入文档的协作方式仍是 `-Build -Shell` 从锁定源码重建。
