# D 模块开发与演示

## 启动

按 startup-guide 配置 local、JDK 17、MySQL 8、JWT_SECRET 和数据库凭据。迁移需在空库或包含 A 迁移的库上运行，保留全部历史迁移。前端使用 npm ci。项目原有 scripts/build.cmd 可以从源码打包。

自编 C++14 需 Linux 容器模式的 Docker Desktop。首次联网准备镜像，之后评测不需要公网。PowerShell 在仓库根目录执行以下命令，数据库与 JWT 环境变量需按启动文档设置好。

```powershell
docker pull gcc:14
$env:D_CONTAINER = 'true'
java -jar backend/target/course-platform.jar --spring.profiles.active=local --server.address=127.0.0.1
```

没有 Docker 时不要设置 D_CONTAINER。D_DEMO_COMPILER 可指向可信 g++.exe 绝对路径，仅运行两个服务端预设示例，其他内容只存档。两者都未配置时仅保存。容器模式失败不会回退到主机执行。仅供本机教学，勿公开部署。

## 验收与答辩

1. 教师登录，建班导入学生，创建课程、关联班级并启用。在课程详情进入图谱。在知识图谱新增章节和两个知识点，搜索并切换树形视图。
2. 创建“两数求和”，关联两个知识点，添加输入 3 5 输出 8、输入 -1 2 输出 1 两组用例。按班发布或按课程内学号分配。学生可以看已加入课程的图谱和分配给自己的实验。
3. 学生先提交 int main(){} 观察 WA，再提交下方程序，确认 AC。历史记录可载入编辑器。教师查看成绩，展开查看最近代码。曾通过表示至少一次 AC，另列最新结果、次数和时间，不折算百分制。
4. 解释事务提交后进入 judgeExecutor，前端每 1.2 秒轮询最近 30 次提交。服务重启会将中断任务标记为失败，需要重交。单机单实例使用。

```cpp
#include <iostream>
int main() {
    long long a, b;
    std::cin >> a >> b;
    std::cout << a + b;
}
```

每个用例单独编译并执行，遇到失败即停止。容器禁网、只读根目录、无宿主目录挂载、非特权用户、1 CPU、384 MB、32 进程、临时空间 64 MB。编译 12 秒，运行 2 秒，标准输出上限约 64 KiB。比较时统一换行并忽略末尾空白。CE 展示截断诊断，WA 不披露隐藏答案。容器不是生产多租户沙箱。

在 backend 目录执行以下命令验证六种结果。Docker 需提前就绪。

```powershell
.\mvnw.cmd test
java -cp "target/classes;target/test-classes" com.courseplatform.module.judge.runner.RunnerSmoke --container
```

## merge 整合版

基线为 48b1066e8b74765c04d530f839db6445364b293b。本机独立启动入口使用 18195，独立 MySQL 使用 33480 的 dmerge_v2 库。其他机器按项目启动指南设置数据库、JWT 等，使用 JDK 17，npm ci，npm run build，再在 backend 下执行 mvnw.cmd clean package。请勿复用旧 D 单机草稿库，旧 D 迁移版本和缺少课程编号的草稿需要单独迁移。此次没有迁移个人旧库。

### 课程权限与实验
- GET /api/knowledge/courses 返回当前账号可见的课程。GET /api/knowledge?courseId=... 返回章节树，POST /api/knowledge/chapters?courseId=... 添加章节。课程详情的入口自动带入 ID。
- GET /api/experiments?courseId=... 读取实验，POST /api/experiments 同时提交 courseId、title、requirements、ids、cases。PUT /api/experiments/{id} 修改草稿，DELETE 需带 courseId。发布后只能修改关联知识点。
- POST /api/practice/{id}/classes/{classId} 将当前班级名单加入分配表，重复请求只补新增学生。后加入学生需重新发布。POST /api/practice/{id}/assign 可按 studentNo 单独分配。学生离开该课程全部关联班级后不可读题、提交或查历史。分配记录和成绩保留。
- 学生 GET /api/practice 和 GET、POST /api/practice/{id} 分别对应题目列表、历史及提交。教师 GET /api/practice/{id}/grades 查看结果。
- 数据库视图 d_enrollment、d_visible_experiment 依赖 A/B 的 class_student、course_class，迁移账号需 CREATE VIEW 权限。课程仍有章节、实验或已绑定题型时，外键阻止删除。

### 作业与题库
- 作业保存与题目保存均支持 knowledgeIds，传空数组清除关联。前端根据选中课程加载章节，编辑回填。作业详情返回 knowledge，题目返回 knowledgeIds。保存与知识点关联处于同一事务。
- 题型新增 courseId，课程名保留兼容原题库、考试。历史题型仅在教师与名称唯一匹配时回填，其他需手动编辑绑定。已有题库且已绑定的题型不能换课，批量移动题目限同课程、同作答方式。C 的考试仍使用原课程名逻辑。
- scripts/test-d-merge.ps1 使用 PowerShell 7，面向本机整合测试服务。每次执行会新增测试师生、课程和提交，避免对正式库运行。需要运行 Docker 及 gcc:14。

## 公共课程数据与 MySQL 5.7 验收

版本基线 48b1066，MySQL 5.7.44，InnoDB，utf8mb4。先备份目标库并核对历史迁移校验值，使用整合版后端启动 Flyway，确认 10 条迁移均成功。建视图需 CREATE VIEW。不要用旧版 D 独立草稿库替换公共库。

演示数据采用独立脚本 scripts/seed-d-courses.sql，避免启动时自动写业务数据。在目标库的独立连接中一次运行完整文件，遇错停止并 ROLLBACK，勿使用 --force。仅匹配 101 至 110 的课程编号、名称关键字、教师 6、同编号班级和实验一作业。expect_one 必须为 1；不符合则全批跳过。courses_to_insert 为 NULL 表示本次无新增。已有章节或实验的课程整门跳过，不覆盖教师自行编辑的数据，也不修补半套数据。

每课 5 章、25 个知识点、2 个实验、6 个用例。按实验一的通用标题选择两项入门知识点，教师可在作业编辑页调整。每项实验连接 2 个知识点。实验保持草稿，由授课教师确认后发布。脚本不创建个人账号、不向学生发布、不写入题库。既有课程 107 的单选题型创建者与授课教师不同，保持未绑定，由管理员确认后在题型编辑页选择正确课程。

本地复验先用 Spring Flyway target 20261231115615 启动 ABC，在隔离测试库准备对应业务数据，取消 target 后启动完整版。确认新增 4 条迁移成功，执行种子脚本两次，第二次无新增。检查教师图谱、实验、作业详情及学生提交。示例验证使用 C++14；Java 和 Web 课程的实验用 C++ 模拟相关业务规则。
