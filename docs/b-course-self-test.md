# B 线：课程管理自测

本次仅验收教师端课程管理。测试请使用单独的 MySQL 8 测试库；删除课程不可恢复。

## 启动与自动测试

在 `frontend` 执行 `npm.cmd ci`（尚未安装依赖时）和 `npm.cmd run build`；再在 `backend` 执行 `.\mvnw.cmd package`，运行单元测试并打包前端。沿用项目启动说明配置 `SPRING_PROFILES_ACTIVE=local`、`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`，再执行 `java -jar target/course-platform.jar`，浏览器打开本机 8081 端口。

Flyway 继续使用已有迁移。课程介绍写入 `course.intro_html`，班级关联写入 `course_class`；这次未新增、更改任何列、表、索引或旧迁移。

## 手动验收

1. 注册两个教师账号。用第一个账号在「班级与学生管理」创建两个班级，进入「课程管理」→「新建课程」。尝试只填空格，预期不提交；再填名称、大纲和课程介绍，选中两个班级后保存，预期回到列表第一页并出现「草稿」。
2. 点击「详情」，检查授课教师姓名、两个班级、大纲换行和介绍排版。刷新详情，或直接打开 `/#/modules/course?courseId=<课程 ID>`，结果应一致。「历史作业」「历史考试」显示未接入提示。
3. 在列表或详情点击「编辑」，确认草稿字段和班级全部回显。更换班级并保存，再次查看详情；之后清空班级选择并保存，详情应显示「暂无关联班级」。
4. 取消一次发布确认，确认课程仍为草稿；再次发布，状态应为「已发布」且不再显示编辑入口。归档后显示「已归档」。直接调用状态接口尝试跳过、重复或回退状态，应得到 409；未知状态应得到 400。
5. 换第二个教师账号：列表不包含第一个教师创建的课程；手工打开第 2 步的详情链接，应显示「课程不存在」。学生调用课程业务接口应得到 403。
6. 用原教师账号删除一门绑定了班级、且无作业或考试关联的课程。列表中不再显示，详情返回 404；从班级模块仍可查看原班级。如果删除的是最后一页的最后一门课程，列表应回到有数据的上一页。
7. 接口边界：提交不存在的班级 ID，应返回 400，且不得留下半成功的课程或关联。创建时不传班级则不绑定；编辑时省略 `classIds` 保留原关联，传 `[]` 清空。

## 接口速查

接口使用教师登录所得的 Bearer token，结果均包在 `ApiResponse.data` 中。

| 方法及路径 | 入参 | 成功结果 |
|---|---|---|
| `GET /api/courses` | 查询参数 `page`、`size`、`keyword`，均可省略 | `items`（各含 `id/name/status`）、`total/page/size` |
| `POST /api/courses` | `name` 必填；`outline`、`introHtml`、`classIds` 选填 | 201 + 课程详情，状态为 `DRAFT` |
| `GET /api/courses/{id}` | 课程 ID | 课程详情 |
| `PUT /api/courses/{id}` | 同创建；只可编辑草稿，省略或留空 `outline/introHtml` 会清空 | 修改后的课程详情 |
| `PUT /api/courses/{id}/status` | `{ "status": "ACTIVE" }` 发布，或 `{ "status": "ARCHIVED" }` 归档 | `id/name/status` |
| `DELETE /api/courses/{id}` | 课程 ID；无请求体 | 200，`data: null` |

详情字段为 `id/name/status/teacherId/teacherName/outline/introHtml/classes/assignmentHistory/examHistory`。班级摘要包含 `id/name/grade/major`。介绍支持段落、标题、粗体等简单排版，服务端移除不允许的标签和属性。

## 后续集成

目前没有作业和考试表，历史字段始终返回空数组。已有服务层单测分别模拟作业和考试引用，验证删除返回 409。接入下游时，应把 `CourseHistoryReader` 对接到正式只读接口，同时确保下游外键禁止删除仍被引用的课程；删除判断不能只查历史记录的当前页。
