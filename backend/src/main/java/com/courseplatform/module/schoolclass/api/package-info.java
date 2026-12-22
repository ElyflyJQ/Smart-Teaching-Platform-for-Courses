/**
 * 班级与学生管理模块的 api 分层。
 *
 * <p>成员 A 对外暴露的只读查询端口预留位置。
 *
 * <p>作用：其他模块需要本模块数据时，只依赖此包的接口与只读 DTO；
 * 具体实现留在 service 层。禁止其他模块直接注入 Mapper 或查询本模块表。</p></p>
 */
package com.courseplatform.module.schoolclass.api;
