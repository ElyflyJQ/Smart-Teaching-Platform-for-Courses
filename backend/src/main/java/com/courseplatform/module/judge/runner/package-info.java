/**
 * 在线评测执行器模块的 runner 分层。
 *
 * <p>成员 D 的本地代码执行端口预留位置。
 *
 * <p>作用：隔离“编译/执行学生代码”的技术细节，业务层只依赖 CodeRunner；
 * 后续实现必须使用白名单命令、临时目录、超时和输出限制，禁止 shell 字符串拼接。</p></p>
 */
package com.courseplatform.module.judge.runner;
