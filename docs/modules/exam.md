# C 线：考试管理

> 负责人：成员 C（崔译文）  
> 范围：教师创建考试并组卷、学生在线作答交卷、客观题自动判分、主观题教师批阅、成绩查看与结果分析  
> 当前状态：后端、前端、迁移脚本与测试已在本地完成，使用 `local` profile 连接 MySQL 运行。

## 1. 拿到了什么

### 后端（`backend`）

| 能力 | 代码位置 | 说明 |
|---|---|---|
| 数据迁移 | `resources/db/migration/V20261230100000__c_question_exam.sql` | 建 `exam`、`exam_class`、`exam_question`、`exam_submission`、`exam_answer` 五张空表，含外键、唯一键和索引 |
| 实体与 Mapper | `module/exam/entity`、`module/exam/mapper` | 考试、考试班级、试卷题目、交卷记录、作答明细 |
| 枚举 | `module/exam/enums/ExamStatus`、`SubmissionStatus` | 考试状态 `NOT_STARTED`/`IN_PROGRESS`/`ENDED` 按当前时间实时计算；交卷状态 `SUBMITTED`（待批阅）/`GRADED`（已出分） |
| 业务服务 | `module/exam/service/impl/ExamServiceImpl` | 考试增删改查、组卷校验、学生作答与判分、批阅、出分、结果统计 |
| 接口控制器 | `module/exam/controller/ExamController` | 教师端 `/api/exams/**`（TEACHER、ADMIN），学生端 `/api/exams/student/**`（STUDENT） |
| 班级只读端口 | `schoolclass/api/ClassQueryFacade` 及实现 | 学生所在班级查询、班级快照（含人数）；只读，不改 A 的班级业务 |
| 题目只读端口 | 调用 `question/api/QuestionQueryFacade` | 组卷、判分、分析时读取题目快照 |
| 课程只读端口 | 调用 `course/api/CourseQueryFacade` | 读取当前账号可用课程名称并校验考试所属课程，不直接访问 B 的 course 表 |

### 前端（`frontend/src`）

- `api/exam.ts`：教师端和学生端全部接口封装；
- `views/exam/ExamListView.vue`：同一路由按角色分两套列表，教师看自己创建的考试（筛选、创建、编辑、删除、详情、分析），管理员看全部考试，学生看自己能参加的考试（状态、我的成绩、进入作答或查看结果）；
- `views/exam/ExamCreateView.vue`：新建/编辑考试共用，选关联班级、按题库挑题、逐题设分值、设起止时间和时长；
- `views/exam/ExamDetailView.vue`：试卷题目与答案、学生交卷列表、批阅弹窗（给主观题逐题打分）；
- `views/exam/ExamAnalysisView.vue`：汇总指标、分数段分布、逐题正确率或平均分；
- `views/exam/ExamTakeView.vue`：学生作答页，倒计时、按题型渲染作答控件、交卷确认；
- `views/exam/ExamResultView.vue`：学生看自己成绩，出分前只显示客观题得分，出分后显示正确答案和解析；
- `config/moduleCatalog.ts`：exam 条目标记为 `ready`，TEACHER、STUDENT 和 ADMIN 可见。

原来的占位外壳 `ExamShellView.vue` 已删除。

## 2. 页面入口

| 页面 | hash 路由 | 角色 |
|---|---|---|
| 考试列表（教师/学生按角色区分） | `/#/modules/exam` | TEACHER、STUDENT、ADMIN |
| 创建考试 | `/#/modules/exam/create` | TEACHER、ADMIN |
| 考试详情与批阅 | `/#/modules/exam/{id}` | TEACHER、ADMIN |
| 编辑考试 | `/#/modules/exam/{id}/edit` | TEACHER、ADMIN |
| 考试结果分析 | `/#/modules/exam/{id}/analysis` | TEACHER、ADMIN |
| 学生作答 | `/#/modules/exam/{id}/take` | STUDENT |
| 学生查看成绩 | `/#/modules/exam/{id}/result` | STUDENT |

学生访问教师端路由、教师和管理员访问学生作答/成绩路由都会被前端守卫拦截，后端接口同样按角色返回 403。管理员使用教师端列表、详情、批阅和分析页面。

## 3. 接口约定

### 3.1 教师端（TEACHER / ADMIN）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/exams?courseName=&status=&keyword=` | 教师为本人创建的考试列表，管理员为全部考试；可按课程过滤，带班级、题数、总分、交卷数、已出分数，以及 `canModify`（是否可编辑删除） |
| POST | `/api/exams` | 新建考试并组卷：`{name,courseName,durationMinutes,startTime,endTime,classIds[],questions:[{questionId,score}]}` |
| GET | `/api/exams/{examId}` | 考试详情：关联班级、试卷题目与答案、`canModify` |
| PUT | `/api/exams/{examId}` | 编辑考试，请求体同新建；整体替换班级和题目 |
| DELETE | `/api/exams/{examId}` | 删除考试 |
| GET | `/api/exams/{examId}/submissions` | 交卷列表：学号、姓名、状态、客观分、主观分、总分、待批主观题数、交卷时间 |
| GET | `/api/exams/submissions/{submissionId}` | 交卷详情：逐题学生答案、客观判分、主观题待打分 |
| POST | `/api/exams/submissions/{submissionId}/grade` | 批阅主观题：`{answers:[{answerId,score}]}`，可以只打部分题 |
| GET | `/api/exams/{examId}/analysis` | 结果分析：汇总指标、分数段、逐题统计 |

### 3.2 学生端（STUDENT）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/exams/student` | 我能参加的考试：我所在班级关联的考试，带状态与我的交卷情况 |
| GET | `/api/exams/student/{examId}` | 作答页内容：不含答案；只有进行中且未交卷时可取 |
| POST | `/api/exams/student/{examId}/submit` | 交卷：`{answers:[{questionId,answerText}]}`，没出现的题按未作答处理 |
| GET | `/api/exams/student/{examId}/result` | 我的成绩：出分前只返回客观分，出分后才返回正确答案和解析 |

### 3.3 期间新增的只读查询

`exam` 模块不直接查 `school_class`、`class_student` 或 `course`，分别通过 `ClassQueryFacade` 和 `CourseQueryFacade` 只读获取；前端创建考试页的班级下拉复用 A 线已有的 `GET /api/classes`，课程下拉使用 `GET /api/questions/courses` 返回的本人现有课程名称。

## 4. 权限与数据规则

1. 教师只能操作自己创建的考试（`created_by`），不是本人创建的回 403，不存在回 404；组卷只能选自己创建的题目，选了别人的题目同样回 403。管理员可操作全部考试，并可选择任意题目组卷。
2. 同一教师同一课程下考试名称不能重复（409）。关联班级必须是存在的班级，至少一个；题目至少一道且不能重复；每题分值大于 0，最多两位小数；结束时间必须晚于开始时间；时长 1～1440 分钟。
3. 只有“未开始且还没有任何人交卷”的考试才能编辑和删除，相关操作在 Service 里再次校验，不只看前端按钮。
4. 考试状态不存库，按当前时间与 `start_time`、`end_time` 比较实时计算；时长只保存为展示字段，学生能否作答只看起止时间，不做单人心跳计时。
5. 学生只能看到自己所在班级（`exam_class` ∩ 自己加入的班级）关联的考试；只能进入进行中的考试作答；同一场考试只能交一次（`exam_submission` 对 `exam_id + student_id` 唯一）。
6. 客观题判分在交卷时立即完成：单选与答案 key 忽略大小写比较；多选把学生答案按逗号、顿号、空格拆开，转大写、去重、排序后再与标准答案比较；判断先把“正确/对”换成 `T`、“错误/错”换成 `F`，其余转大写后比较（即正确答案写 `T` 或 `F`）；填空去首尾空格且忽略大小写比较。客观题答对得该题满分，否则 0 分。
7. 主观题得分只能由教师在 0 到该题满分之间打分（两位小数）。试卷没有主观题时交卷后直接 `GRADED`；有主观题时为 `SUBMITTED`，等所有主观题都有分数后转 `GRADED` 并记录 `graded_at`。总分 = 客观分 + 主观分。
8. 成绩结果：`GRADED` 之前，学生只看到客观题得分和自己的作答，正确答案与解析不下发；`GRADED` 之后显示总分、逐题得分、正确答案和解析。
9. 结果分析口径：平均分、最高分、最低分只统计已出分的答卷；及格线 = 满分 × 60%；分数段为 0-59、60-69、70-79、80-89、90-100 五档（按得分占满分比例划分）；逐题统计中客观题给作答人数、正确人数、正确率、平均分，主观题给作答人数、已批人数、待批人数、平均分。

## 5. 本地启动与验收

### 5.1 启动

环境变量与 A 线相同，启动后 Flyway 自动建 C 的五张考试表，同时依赖 A 线已有的 `sys_user`、`school_class`、`class_student` 表；课程名称在新增/编辑考试时通过课程模块只读校验。

### 5.2 验收主线

1. 教师登录进入“考试管理”，点“创建考试”，填名称并从课程下拉中选择本人负责的现有课程，选关联班级，从自己题库里挑题并设分值，设置起止时间后保存，跳到考试详情；管理员可查看全部考试并选择课程和题目组卷；
2. 未开始且无人交卷时，列表里能看到“编辑”“删除”，考试开始后按钮消失，后端也会拒绝修改；
3. 学生账号登录进入“考试管理”，能看到所在班级的考试，进行中的考试点“进入作答”，按题型作答，看到倒计时和已作答计数，交卷；
4. 交卷后跳到结果页，此时只显示客观题得分和“待批阅”提示，不显示正确答案；
5. 教师打开考试详情，点学生“查看 / 批阅”，给主观题打分，全部打完提示“批阅完成，成绩已出”；
6. 学生刷新结果页，看到总分、每题得分、正确答案和解析；
7. 教师打开“结果分析”，看到平均分、及格率、分数段和逐题正确率；
8. 学生访问 `/#/modules/question`、教师访问 `/#/modules/exam/{id}/take` 都应跳到 `/forbidden`。

### 5.3 自动化检查

- 后端：开发时在临时库跑过 182 项接口联调断言（覆盖权限、格式校验、判分、批阅、出分、统计口径），全部通过；
- 前端：`npm run type-check`、`npm run build` 通过；
- 浏览器端到端：用 puppeteer 跑通教师建题、学生作答交卷、教师批阅出分、学生看已出分结果、权限守卫整条链路，42 项全部通过；
- 接口耗时：远程 MySQL 下单客户端连续请求 20 次，登录、题型列表、题目分页、考试详情、结果分析的平均响应时间在 0.3～1.1 秒之间。

## 6. 与后续模块的衔接

- 考试仍使用自己的 `exam.course_name` 字段；课程下拉和新增/编辑校验通过课程模块只读端口获取 B 的课程数据，不新增外键；
- 作业与考试在 B 的作业模块里可以复用“客观题自动判分”的归一化规则，目前该逻辑写在 `ExamServiceImpl` 内部；
- D 的实验与在线评测和考试相互独立，暂无接口依赖。

## 7. 待确认问题

1. 是否需要限制学生“开始作答即计时”的独立时长（现在是整场统一按起止时间，到时自动禁交）；
2. 是否需要成绩导出（Excel）和成绩公示开关；
3. 是否需要考试再次开放（补考）功能，目前不支持。
