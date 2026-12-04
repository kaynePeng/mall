package com.mall.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 分页返回结构。
 * 字段名必须与前端 src/api/types.ts 的 PageResult 保持一致：list / total / page / pageSize。
 */
@Schema(description = "分页返回结构")
@Data
public class PageResult<T> {

    @Schema(description = "总记录数")
    private long total;

    @Schema(description = "当前页码，从 1 开始")
    private long page;

    @Schema(description = "每页条数")
    private long pageSize;

    @Schema(description = "当前页数据")
    private List<T> list;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.total = page.getTotal();
        r.page = page.getCurrent();
        r.pageSize = page.getSize();
        r.list = page.getRecords();
        return r;
    }

    public static <T> PageResult<T> of(long total, long page, long pageSize, List<T> list) {
        PageResult<T> r = new PageResult<>();
        r.total = total;
        r.page = page;
        r.pageSize = pageSize;
        r.list = list;
        return r;
    }

    public static <T> PageResult<T> empty(long page, long pageSize) {
        return of(0, page, pageSize, List.of());
    }
}


