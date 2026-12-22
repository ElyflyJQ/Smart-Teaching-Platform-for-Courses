package com.courseplatform.common.api;

/**
 * 通用分页查询参数外壳。
 *
 * <p>作用：作为各模块分页请求 DTO 的公共部分；业务筛选条件仍应放在各模块自己的 DTO 中。</p>
 *
 * @param page 页码，从 1 开始，小于 1 时按 1 处理
 * @param size 每页条数，默认 10，限制在 1–100
 */
public record PageQuery(long page, long size) {

    public PageQuery {
        page = Math.max(page, 1);
        size = size < 1 ? 10 : Math.min(size, 100);
    }

    /** 默认第一页、每页 10 条。 */
    public static PageQuery defaults() {
        return new PageQuery(1, 10);
    }

    /** 转换为 MyBatis-Plus 可直接使用的起始偏移量。 */
    public long offset() {
        return (page - 1) * size;
    }
}

