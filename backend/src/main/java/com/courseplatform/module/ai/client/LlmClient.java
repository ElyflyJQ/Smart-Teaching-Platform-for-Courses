package com.courseplatform.module.ai.client;

/**
 * 外部大模型访问端口（由成员 B 提供实现）。
 *
 * <p>作用：把模型 HTTP 细节与 AiService 解耦。后续可在实现中定义同步调用或流式调用方法；
 * 地址、模型名与密钥从环境变量读取，调用需设置超时并记录脱敏日志。</p>
 *
 * <p>当前仅为空接口外壳，未连接任何模型。</p>
 */
public interface LlmClient {
    // TODO(B): 定义模型调用/流式回调方法，并增加基于 HTTP 客户端的实现。
}
