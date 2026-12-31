# C 线：题型和题库管理

> 负责人：成员 C（崔译文）  
> 范围：课程题型、题型下的题库、题库里的题目录入与批量操作  
> 当前状态：后端、前端、迁移脚本与测试已在本地完成，使用 `local` profile 连接 MySQL 运行。

## 1. 拿到了什么

### 后端（`backend`）

| 能力 | 代码位置 | 说明 |
|---|---|---|
| 数据迁移 | `resources/db/migration/V20261230100000__c_question_exam.sql` | 建 `question_type`、`question_bank`、`question` 三张空表，含唯一键、外键和索引 |
| 实体与 Mapper | `module/question/entity`、`module/question/mapper` | MyBatis-Plus 实体与基础 Mapper |
| 枚举 | `module/question/enums/AnswerMode`、`Difficulty` | 作答方式 5 种：`SINGLE_CHOICE`、`MULTIPLE_CHOICE`、`TRUE_FALSE`、`FILL_BLANK`、`SUBJECTIVE`；难度 3 种：`EASY`、`MEDIUM`、`HARD` |
| 业务服务 | `module/question/service/impl/QuestionServiceImpl` | 题型、题库、题目增删改查，题目分页筛选，批量删除/移动/改难度，归属与格式校验 |
| 对外端口 | `module/question/api/QuestionQueryFacade`、`QuestionBrief` | 只读查询题目快照，供 exam 模块组卷、判分、结果分析使用，其他模块不直接查 question 表 |
| 接口控制器 | `module/question/controller/QuestionController` | `/api/questions` 下全部接口，类上限定 `TEACHER` 角色 |

### 前端（`frontend/src`）

- `api/question.ts`：题型、题库、题目全部接口封装与枚举中文映射；
- `views/question/QuestionTypeListView.vue`：题型列表，按课程、关键词筛选，弹窗新建/编辑，删除确认；
- `views/question/QuestionBankListView.vue`：某题型下的题库列表，弹窗新建/编辑，删除确认；
- `views/question/QuestionListView.vue`：某题库下的题目分页列表，按难度、关键词筛选，编辑/删除，入口按钮去新建题目和批量操作；
- `views/question/QuestionFormView.vue`：新建/编辑题目共用一个页面，按题型作答方式切换作答控件；
- `views/question/QuestionBatchView.vue`：批量改难度、批量移动到其他题库、批量删除；
- `config/moduleCatalog.ts`：question 条目标记为 `ready`，只对 `TEACHER` 显示。

原来的占位外壳 `QuestionBankShellView.vue` 已删除。

## 2. 页面入口

| 页面 | hash 路由 | 角色 |
|---|---|---|
| 题型列表 | `/#/modules/question` | TEACHER |
| 题型下的题库列表 | `/#/modules/question/types/{typeId}` | TEACHER |
| 题库下的题目列表 | `/#/modules/question/banks/{bankId}` | TEACHER |
| 新建题目 | `/#/modules/question/new?bankId={bankId}` | TEACHER |
| 编辑题目 | `/#/modules/question/{id}/edit?bankId={bankId}` | TEACHER |
| 批量操作题目 | `/#/modules/question/batch?bankId={bankId}` | TEACHER |

学生、管理员访问以上路由时前端守卫跳转到 `/forbidden`，后端接口也会返回 403。

## 3. 接口约定

返回格式与 A 线一致：成功 `{ code: 0, message: "成功", data, timestamp }`，失败用 HTTP 状态加业务码（40000 参数、40300 无权限、40400 不存在、40900 冲突）。

所有接口都在 `/api/questions` 下，都要求登录教师身份，只能操作 `created_by` 为自己的数据。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/questions/courses` | 当前教师用过的课程名称（去重排序），供课程下拉使用 |
| GET | `/api/questions/types?courseName=&keyword=` | 题型列表，返回题库数、题目数 |
| POST | `/api/questions/types` | 新建题型：`{courseName,name,answerMode,description?}` |
| PUT | `/api/questions/types/{typeId}` | 编辑题型；题型下已有题库时不能改作答方式 |
| DELETE | `/api/questions/types/{typeId}` | 删除题型；题型下还有题库时拒绝 |
| GET | `/api/questions/types/{typeId}/banks` | 题型下属题库列表，带题目数量 |
| POST | `/api/questions/types/{typeId}/banks` | 在题型下新建题库：`{name,description?}` |
| GET | `/api/questions/banks/options?courseName=` | 当前教师全部题库，供批量移动的目标题库下拉 |
| PUT | `/api/questions/banks/{bankId}` | 编辑题库 |
| DELETE | `/api/questions/banks/{bankId}` | 删除题库；题库下还有题目时拒绝 |
| GET | `/api/questions?bankId=&difficulty=&keyword=&page=&size=` | 题目分页列表（`page` 默认 1，`size` 默认 10） |
| GET | `/api/questions/{questionId}` | 题目详情，含选项、答案、解析 |
| POST | `/api/questions` | 新建题目：`{bankId,stem,options?,answer,analysis?,difficulty}` |
| PUT | `/api/questions/{questionId}` | 编辑题目 |
| DELETE | `/api/questions/{questionId}` | 删除题目；已被考试引用时拒绝 |
| POST | `/api/questions/batch/delete` | 批量删除：`{ids}`，全有或全无 |
| POST | `/api/questions/batch/move` | 批量移动：`{ids,targetBankId}`，目标题库须本人名下且作答方式相同 |
| POST | `/api/questions/batch/difficulty` | 批量改难度：`{ids,difficulty}` |

批量接口返回 `{ affected }`，表示实际处理的题目数量。

## 4. 权限与数据规则

1. 题型、题库、题目都记录 `created_by`，Service 每次按当前登录教师校验归属：对象不存在返回 404，存在但不是本人创建的回 403（提示只能操作自己创建的数据）。
2. 同一教师、同一课程下题型名称唯一；同一题型下题库名称唯一，冲突返回 409。
3. 单选题：选项至少 2 个且 key 不重复，服务端把 key 统一成大写；答案必须是某个选项 key。多选题：答案按选项 key 排序后以英文逗号拼接保存，至少一个 key。判断题：服务端固定两个选项（T 正确、F 错误），答案只能是 `T` 或 `F`。填空题、简答题不存选项，答案为文本。
4. 题型的作答方式决定了题库里题目答案的格式，所以题型下已有题库后不允许再改作答方式。
5. 删除顺序必须是 题目 → 题库 → 题型：题库下有题目不能删题库，题型下有题库不能删题型；题目被试卷引用（`exam_question` 外键）时不能删除，批量删除里只要有一道被引用整体失败。
6. 批量移动只能移到同一教师名下、作答方式相同的题库，避免单选题目落进多选题库。
7. 课程字段当前存课程名称文本 `course_name`，B 的课程模块合入后通过新增迁移补 `course_id`，不改动已有脚本。
8. 数据库是 MySQL 5.7，不执行 CHECK 约束，难度和作答方式等枚举值由 Java enum 加 Service 校验。

## 5. 本地启动与验收

### 5.1 必要环境变量

与 A 线相同：`SPRING_PROFILES_ACTIVE=local`、`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`，前端 `npm run dev` 代理到 `http://localhost:8081`。Flyway 启动时会自动在库里建 C 的三张表。

### 5.2 验收主线

1. 用教师账号登录，左侧进入“题型和题库管理”，新建一个课程题型（如 软件工程 · 单选题），再建第二个题型（简答题）用于对比；
2. 进入题型，新建题库，打开题库进入题目列表；
3. 新建单选题目，填写题干、选项、答案、解析、难度；再建一道多选题和一道简答题，答案保存格式分别是 `A,C`、`A`、`T/F`；
4. 在题目列表按难度和关键词搜索，编辑一道题目，确认回填正确；
5. 进入批量操作页，全选后改难度、移动到另一个同作答方式的题库、再移回；
6. 删除有题目的题库、有题库的题型，应提示不能删除；删除被考试引用的题目也应被拒绝；
7. 用学生账号访问 `/#/modules/question`，应跳到 `/forbidden`。

### 5.3 自动化检查

- 前端：`npm run type-check`、`npm run build` 均通过；
- 浏览器端到端（开发时在临时库执行，未提交）：用 puppeteer 驱动 Chrome 覆盖题型/题库/题目增删改、批量改难度与移动、权限守卫，42 项全部通过。

## 6. 与后续模块的衔接

- exam 模块只通过 `QuestionQueryFacade.findQuestions` 只读获取题目快照，不直接访问 question 表；D 的知识图谱关联题目时也可以复用这个接口；
- B 的课程模块合入后，需要把 `course_name` 文本升级为课程外键，并同步改前端课程选择和筛选；
- 题目图片、公式等富内容暂不支持，只存纯文本。

## 7. 待确认问题

1. 课程字段升级为 `course_id` 的时机，取决于 B 线什么时候给出课程表结构；
2. 题型是否需要做成系统预置（单选/多选/判断/填空/简答默认存在），现在是教师自己建；
3. 是否需要题目导入导出（Excel），目前没有做。
