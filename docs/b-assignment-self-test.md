# B 线：作业管理自测

## 启动

1. 使用独立 MySQL 8 测试库，沿用项目启动配置设置 `SPRING_PROFILES_ACTIVE=local`、`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`。
2. 在 `frontend` 执行 `npm.cmd ci`（尚未安装依赖时）、`npm.cmd run build`；在 `backend` 执行 `.\mvnw.cmd package`。单独运行作业单测可用 `.\mvnw.cmd -Dtest=AssignmentServiceImplTest test`。
3. 在 `backend` 执行 `java -jar target/course-platform.jar`。确认 Flyway 应用了 `V20261231105400__b_assignment.sql`，通过本机 8081 端口登录测试。

## 操作路径

1. **准备账号与数据**：注册教师甲、教师乙。教师甲在班级管理建立甲班、乙班；分别导入学生。甲班至少有两名学生。教师甲建课程并只关联甲班。
2. **教师创建与编辑**：进入「作业管理 → 新建作业」。先选课程，预期只能选甲班；填标题、纯文本要求、早于当前时间的开始时间和晚于当前时间的截止时间。保存后进入详情，状态为「进行中」，名册显示甲班在册学生为未交。编辑要求并重新保存；尝试截止时间等于开始时间，预期提示错误并保留输入。
3. **学生提交与重交**：用甲班学生登录，从作业列表按课程、班级、时段、本人提交状态筛选。查看要求，提交第一版，再重交第二版。刷新后应只见第二版；教师列表中提交人数只加一。
4. **教师批改与改分**：从「详情与批改」打开已交学生的批改弹窗，检查正文为第二版。空分数、非整数、负数、101 均不可保存；分别验证 0、100 两端。填评语、保存后再改分；学生刷新详情可见最新评分、评语和批改时间。未交学生无批改入口，直接请求批改 API 返回 409。若学生在截止前再次提交，旧分数和评语清空。
5. **权限与截止**：教师乙和不在甲班的学生，访问具体作业详情均应见 403。学生不能读取批改名单或批改他人，教师不能提交。管理员可查看、创建和批改任意课程的作业，批改人为管理员本人，同样不能提交作业。另建一个未开始和一个已截止的作业，用学生账号分别确认不能提交。恰好开始时可提交；恰好截止时不可提交。
6. **检查数据一致性**：直接调用创建/编辑接口传未关联的乙班，预期 400，已有作业不变；传不存在课程或班级，预期 404。作业已有提交时更换课程或班级应被拒绝（409）。尝试删除已有作业的课程，原课程接口应因外键引用拒绝。课程详情的历史区块仍是占位。

## 接口速查

所有成功结果都在 `ApiResponse.data`。时间是北京时间，采用 `YYYY-MM-DDTHH:mm:ss`（无偏移）；分页统一为 `items/total/page/size`。

| 方法与路径 | 调用者与入参 | 成功结果 |
|---|---|---|
| `GET /api/assignments` | 教师/学生/管理员；`page,size,courseId,classId,status,submissionStatus` 均可选 | 分页作业摘要（管理员为全部课程） |
| `GET /api/assignments/options` | 教师/学生/管理员 | 权限范围内的 `courses`、`classes`（管理员为全部）；班级选项包含 `courseId` |
| `POST /api/assignments` | 教师/管理员；`courseId,classId,title,requirement,startAt,deadline` | 201，作业详情 |
| `GET /api/assignments/{id}` | 教师/学生/管理员 | `assignment`（摘要）、`requirement`、`mySubmission`（教师和管理员恒为 null） |
| `PUT /api/assignments/{id}` | 教师/管理员；同创建 | 更新后的作业详情 |
| `PUT /api/assignments/{id}/submission` | 学生；`{ "content": "答题文本" }` | 本人最新提交 |
| `GET /api/assignments/{id}/submissions` | 教师/管理员；`page,size` 可选 | 分页学生名单，含学号、在册情况、提交、评分和评语 |
| `PUT /api/assignments/{id}/submissions/{studentId}/grade` | 教师/管理员；`score`（0–100 整数必填）、`comment`（选填） | 更新后的提交及批改结果 |

- 作业摘要：`id/courseId/courseName/classId/className/title/startAt/deadline/status/submittedCount/studentCount/mySubmitted`。
- `status`：`NOT_STARTED / IN_PROGRESS / CLOSED`。每次查询实时计算；详情打开较久可点「刷新状态」，提交时服务端会再次校验。
- `submissionStatus`：`SUBMITTED / NOT_SUBMITTED`。教师口径是有没有学生提交，学生口径是本人是否提交。
- 总人数按当前在册学生统计，已交人数按提交记录去重。已离班但有历史提交的学生仍出现在教师名册中，因此名单与在册总人数可能不同。

## 暂不处理

不实现附件、课程历史聚合、考试、图谱或 AI 助教。是否允许截止后补交、是否保留历史版本、是否另设成绩发布开关，等老师复核；目前禁止补交，只保留最新版本，批改结果立即对本人可见。学生权限会随班级成员/课程班级关联变化，已离班学生不再能访问该作业。
