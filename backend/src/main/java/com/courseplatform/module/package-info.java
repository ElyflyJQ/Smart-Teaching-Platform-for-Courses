/**
 * 业务模块根包：四个成员按业务域纵向负责。
 *
 * <p>作用：所有业务代码放在 module.&lt;域名&gt; 下，每个模块自包含 controller/service/mapper/entity/dto。
 * 公共能力位于 common/config/security，不要反向依赖具体业务模块。</p>
 *
 * <ul>
 *   <li>A：user、schoolclass</li>
 *   <li>B：course、assignment、ai</li>
 *   <li>C：question、exam</li>
 *   <li>D：knowledge、experiment、judge</li>
 * </ul>
 *
 * <p>依赖方向：user ← schoolclass ← course ← assignment ← ai；
 * course ← question ← exam；course ← knowledge / experiment → judge。
 * 跨模块读取只走对方 api 包的只读端口，禁止直接访问对方 Mapper 或表。</p>
 */
package com.courseplatform.module;
