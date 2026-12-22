package com.courseplatform.module.judge.runner;

/**
 * 本地编译/执行端口（由成员 D 提供实现）。
 *
 * <p>作用：隔离评测执行细节，JudgeService 只依赖本接口。后续实现负责创建临时目录、
 * 以白名单命令运行、采集 stdout/stderr、超时强杀与清理；不得把用户输入拼入 shell。</p>
 *
 * <p>当前仅为空接口外壳，不执行任何代码。首期语言待确认，默认建议只支持 Python 3。</p>
 */
public interface CodeRunner {
    // TODO(D): 定义执行请求/结果模型与 execute(...) 方法，再提供受限本地进程实现。
}
