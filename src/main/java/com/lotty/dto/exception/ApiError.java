package com.lotty.dto.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.lotty.dto.ErrorCode;
import java.time.Instant;
import java.util.Map;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@JsonInclude(JsonInclude.Include.NON_NULL)
@RequiredArgsConstructor
public class ApiError {
    @Builder.Default private Instant timestamp = Instant.now();
    private ErrorCode code;
    private String message;
    private String path;
    private Map<String, Object> details;

    public static ApiErrorBuilder<?, ?> from(ErrorCode code, String message, String path) {
        return ApiError.builder().code(code).message(message).path(path);
    }
}
