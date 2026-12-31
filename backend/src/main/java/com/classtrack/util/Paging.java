package com.classtrack.util;

import com.classtrack.dto.common.ApiResponse;
import com.classtrack.dto.common.PageMeta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

public final class Paging {

    private static final int MAX_SIZE = 100;

    private Paging() {
    }

    /** Clamps what the client asked for, so one request cannot read the whole school. */
    public static Pageable of(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_SIZE));
    }

    public static <T> ApiResponse<List<T>> response(Page<T> page) {
        return ApiResponse.page(page.getContent(),
                new PageMeta(page.getNumber(), page.getSize(), page.getTotalElements()));
    }
}
