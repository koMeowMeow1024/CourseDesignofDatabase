package com.scms.common;

import lombok.Data;

/**
 * 分页响应。
 */
@Data
public class PageResult<T> {
    private java.util.List<T> list;
    private long total;
    private int page;
    private int size;

    public static <T> PageResult<T> of(java.util.List<T> list, long total, int page, int size) {
        PageResult<T> r = new PageResult<>();
        r.list = list;
        r.total = total;
        r.page = page;
        r.size = size;
        return r;
    }
}
