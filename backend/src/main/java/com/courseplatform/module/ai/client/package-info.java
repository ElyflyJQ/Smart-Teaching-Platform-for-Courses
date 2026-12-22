/**
 * 课程 AI 助教模块的 client 分层。
 *
 * <p>成员 B 的外部模型适配端口预留位置。
 *
 * <p>作用：隔离模型供应商差异，业务层只依赖 LlmClient 接口；
 * 后续实现负责超时、错误翻译、流式输出与密钥读取，不在业务层散落 HTTP 调用。</p></p>
 */
package com.courseplatform.module.ai.client;
