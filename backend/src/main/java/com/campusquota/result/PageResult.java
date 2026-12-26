package com.campusquota.result;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class PageResult<T> implements Serializable {

    private List<T> items;
    private Long pageNo;
    private Long pageSize;
    private Long total;
    private Long totalPages;

    public static <T, P> PageResult<T> of(List<T> items, Page<P> page) {
        PageResult<T> result = new PageResult<>();
        result.setItems(items);
        result.setPageNo(page.getCurrent());
        result.setPageSize(page.getSize());
        result.setTotal(page.getTotal());
        result.setTotalPages(page.getPages());
        return result;
    }
}
