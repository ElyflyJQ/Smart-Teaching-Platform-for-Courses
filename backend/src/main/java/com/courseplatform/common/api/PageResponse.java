package com.courseplatform.common.api;

import java.util.List;

/**
 * 统一分页响应结构。
 *
 * <p>作用：列表接口统一返回 items、total、page、size，前端分页组件无需因模块不同而写不同适配。</p>
 *
 * @param items 当前页数据
 * @param total 总记录数
 * @param page  当前页码，从 1 开始
 * @param size  每页条数
 * @param <T>   元素类型
 */
public record PageResponse<T>(List<T> items, long total, long page, long size) {

    public PageResponse {
        items = items == null ? List.of() : List.copyOf(items);
    }

    /** 创建统一分页响应。 */
    public static <T> PageResponse<T> of(List<T> items, long total, long page, long size) {
        return new PageResponse<>(items, total, page, size);
    }
}

