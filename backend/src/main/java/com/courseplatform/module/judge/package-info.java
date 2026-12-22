/**
 * 在线评测执行器模块（成员 D 负责）。
 *
 * <p>作用：纵向承载该业务域从接口到数据库访问的完整实现。本包当前只有接口/控制器外壳。</p>
 * <p>功能范围：</p>
 * <ul>
 *       <li>维护 judge_task 状态：PENDING → RUNNING → SUCCESS / FAILED / TIMEOUT</li>
 *       <li>通过有界线程池（judgeExecutor）领取任务，在独立临时目录运行，不引入 MQ/Redis</li>
 *       <li>使用白名单解释器路径和 ProcessBuilder 参数调用，禁止 shell 拼接；限制时间、输出和并发</li>
 *       <li>本地方案只用于课程演示，不是生产级沙箱；不得将评测接口暴露公网</li>
 * </ul>
 * <p>数据归属：judge_task（评测结果明细可按需 JSON/字段拆分）。</p>
 * <p>依赖约定：被 experiment 调用；runner 包定义 CodeRunner 端口，真实实现由 D 补充。</p>
 * <p>分层：controller（REST 入口）、service（业务与事务）、mapper（仅本模块表）、
 * entity（表映射）、dto（入参/出参）；跨模块只使用本模块 api 包暴露的只读接口。</p>
 */
package com.courseplatform.module.judge;
