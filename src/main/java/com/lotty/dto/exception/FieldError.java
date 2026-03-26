package com.lotty.dto.exception;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FieldError {
    private String field;
    private String issue;
    private Object rejectedValue;
}
