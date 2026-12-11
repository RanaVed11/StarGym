package com.stargym.dto;

import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class CommonDtos {
    private CommonDtos() {}

    public record MessageResponse(String message) {}

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <E, T> PageResponse<T> of(Page<E> p, Function<E, T> mapper) {
            return new PageResponse<>(p.getContent().stream().map(mapper).toList(),
                    p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }

    public record ApiError(int status, String error, String message, Map<String, String> fieldErrors, String timestamp) {
        public static ApiError of(int status, String error, String message, Map<String, String> fields) {
            return new ApiError(status, error, message, fields, Instant.now().toString());
        }
    }
}
