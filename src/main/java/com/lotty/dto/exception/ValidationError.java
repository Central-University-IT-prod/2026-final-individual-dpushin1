package com.lotty.dto.exception;

import com.lotty.dto.ErrorCode;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
public class ValidationError extends ApiError {
    private List<FieldError> errors;

    public static ValidationErrorBuilder<?, ?> from(String path, List<FieldError> errors) {
        return ValidationError.builder()
                .code(ErrorCode.VALIDATION_FAILED)
                .message("Некоторые поля не прошли валидацию")
                .path(path)
                .errors(errors);
    }
}
