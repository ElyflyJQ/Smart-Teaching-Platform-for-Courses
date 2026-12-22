/**
 * 课程 AI 助教模块（成员 B 负责）。
 *
 * <p>作用：纵向承载该业务域从接口到数据库访问的完整实现。本包当前只有接口/控制器外壳。</p>
 * <p>功能范围：</p>
 * <ul>
 *       <li>AI 会话页、会话历史页、会话菜单；历史按当前登录学生隔离</li>
 *       <li>根据作业题目自动生成 AI 解析：读取 assignment 的标题与要求作为上下文</li>
 *       <li>由后端经 LlmClient 调用外部模型，可选 SSE 流式返回；API Key 只在后端环境变量</li>
 *       <li>仅实现课程基线对话与按题解析，不扩展通用聊天平台、不引入独立 Python 服务</li>
 * </ul>
 * <p>数据归属：ai_conversation、ai_message。</p>
 * <p>依赖约定：依赖 assignment（只读题目上下文）、user；对外部模型只依赖 client 包端口。</p>
 * <p>分层：controller（REST 入口）、service（业务与事务）、mapper（仅本模块表）、
 * entity（表映射）、dto（入参/出参）；跨模块只使用本模块 api 包暴露的只读接口。</p>
 */
package com.courseplatform.module.ai;
