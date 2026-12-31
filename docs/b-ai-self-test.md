# B 线：课程 AI 助教自测

## 启动

1. 建独立 MySQL 8 测试库，按仓库启动方式给后端设置 `SPRING_PROFILES_ACTIVE=local`、`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`。不要使用组内正式库做联调。
2. 给 **Java 后端进程**设置模型环境变量：`AI_BASE_URL`（OpenAI 兼容的基础地址，例如 `http://127.0.0.1:18090/v1`，也可填完整的 `/chat/completions` 地址）、`AI_API_KEY`、`AI_MODEL`。可选：`AI_CONNECT_TIMEOUT_MS`（默认 3000）、`AI_READ_TIMEOUT_MS`（默认 10000）、`AI_MAX_TOKENS`（默认 800）、`AI_HISTORY_LIMIT`（默认 6，即最近三轮）。局域网以外的服务使用 HTTPS；仅在获准向供应商发送课程资料时配置真实服务。不要将变量值写入前端、仓库或 Flyway。本机可用支持该 HTTP 协议的替身：接收 POST 后返回 `{"choices":[{"message":{"content":"请先梳理题目要求，再按步骤检查。"}}]}`。
3. 在 `frontend` 执行 `npm.cmd run build`（未装依赖先执行 `npm.cmd ci`）。在 `backend` 执行 `.\mvnw.cmd -B test`、`.\mvnw.cmd -B package`，再执行 `java -jar target/course-platform.jar`。确认 Flyway 执行 `V20261231115615__b_ai.sql`，访问本机 8081。若 Windows Wrapper 自身启动失败，可用同版本 Maven 3.9.12 的 `mvn.cmd` 执行相同目标。
4. 单独运行助教服务测试：`.\mvnw.cmd -B -Dtest=AiServiceImplTest test`。`shell` 模式继续不连接 MySQL 或模型，`GET /api/ai/_shell` 返回 501。

## 操作路径

1. **准备测试账号**：用教师账号建立甲班和乙班，每班至少一个学生；建立课程甲关联甲班、课程乙关联乙班，各创建一份有不同标题和要求的作业。使用不同浏览器会话或分别登录。
2. **会话与问答**：学生甲进入「课程 AI 助教 → 新建会话」，发送一个课程学习问题。应收到一条助手回复，刷新并从左侧打开原会话后，问题与回复仍按先后顺序显示。模型返回的 HTML 如果存在，必须按文本显示。再发一条，最新会话应排在前面。
3. **作业解析**：从课程甲作业详情点「用 AI 助教解析作业」，确认「生成作业解析」。预期新增一个带作业标题的个人会话，含解析请求及助手回复。用替身验证模型请求中含当前作业的标题、要求及截止时间，不含作业提交、评语、账号身份、其他同学历史；后续提问也使用该作业上下文。作业题目快照只存于服务端，不在 DTO 中下发。
4. **隔离与越权**：学生乙的列表不出现甲的会话；用乙的 JWT 直接请求甲的会话详情和发送消息应得到 404。请求解析甲班作业或创建绑定不可见课程的会话应得到 403；不存在的作业返回 404。同一个请求同时传作业和不匹配的课程 ID，应该返回 400。教师或管理员调用正式接口应得到 403。已移出班级的学生不能再打开或使用关联会话；列表中其标题和绑定会被隐藏。
5. **降级和原子性**：清除任一模型变量并重启同一个测试库。会话列表、历史及新建空会话仍可使用；发送和生成解析返回 HTTP 503、业务码 50301。页面保留输入，刷新后不应有半条消息或因生成失败产生的空解析会话。让替身返回失败状态也应得到 503，不透传上游正文。并发向同一个会话发送时，基于旧历史的那次返回 409；刷新后再试。

## 接口速查

以下路径以 `/api/ai` 为前缀。成功结果在 `ApiResponse.data`；时间为北京时间。

| 方法与路径 | 入参 | 成功结果 |
|---|---|---|
| `GET /conversations` | `page,size`，可省略 | `items,total,page,size`；会话项含 `id,title,courseId,assignmentId,assignmentTitle,updatedAt` |
| `GET /conversations/{id}` | 会话 ID | `{conversation,messages}` |
| `POST /conversations` | JSON 对象；`title,courseId,assignmentId` 均可省略 | 201，空会话详情 |
| `POST /conversations/{id}/messages` | `{content}`，1–2000 字符 | 写入问答后的会话详情 |
| `POST /conversations/assignment/{assignmentId}/analyze` | 作业 ID，无请求体 | 201，新的作业解析会话详情 |

## 当前口径

- 仅学生操作本人会话；不做教师预览、附件、通用聊天或 SSE。未绑定作业时用于课程学习问答。
- 每次发送最多带回当前会话最近若干条历史（默认 6 条、即最近三轮，可由 `AI_HISTORY_LIMIT` 配置），每条旧消息最多取 1500 字符；用户可查看完整文本历史。课程/作业可见性沿用当前课班成员口径，不新增作业时间限制。普通问答与作业解析使用两套提示词模板；网络或超时失败最多重试一次，仍失败返回 503。
- 老师待确认：使用哪个模型与供应商、密钥申请和轮换方式、课程正文是否允许发往外部、是否需要流式回复、历史长度与配额。
