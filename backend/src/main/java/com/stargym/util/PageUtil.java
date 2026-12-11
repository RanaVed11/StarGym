package com.stargym.util;

import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageUtil {
    private PageUtil() {}

    /** Builds a safe Pageable: page size capped at 100, sort field must be on the whitelist. */
    public static Pageable of(int page, int size, String sortBy, String dir, Set<String> allowed, String defaultSort) {
        int s = Math.min(Math.max(size, 1), 100);
        int p = Math.max(page, 0);
        String field = (sortBy != null && allowed.contains(sortBy)) ? sortBy : defaultSort;
        Sort.Direction d = "asc".equalsIgnoreCase(dir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(p, s, Sort.by(d, field).and(Sort.by(Sort.Direction.DESC, "id")));
    }
}
