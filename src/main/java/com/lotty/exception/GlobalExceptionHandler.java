package com.lotty.exception;

import com.lotty.dto.ErrorCode;
import com.lotty.dto.exception.ApiError;
import com.lotty.dto.exception.FieldError;
import com.lotty.dto.exception.ValidationError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

// тут помогала быстро ллмка перенести с прошлого проекта класс
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        Throwable cause = ex.getCause();
        return switch (cause) {
            case InvalidFormatException invalidFormatEx ->
                    handleInvalidFormatError(invalidFormatEx, request);
            case StreamReadException _ ->
                    buildErrorResponse(
                            HttpStatus.BAD_REQUEST,
                            ErrorCode.BAD_REQUEST,
                            "Невалидный JSON",
                            request,
                            Map.of("hint", "Проверьте синтаксис, запятые и кавычки"));
            case MismatchedInputException mismatchEx ->
                    handleMissingFieldError(mismatchEx, request);

            default ->
                    buildErrorResponse(
                            HttpStatus.BAD_REQUEST,
                            ErrorCode.BAD_REQUEST,
                            "Ошибка чтения запроса",
                            request,
                            Map.of("original_error", ex.getMessage()));
        };
    }

    private ResponseEntity<ApiError> handleInvalidFormatError(
            InvalidFormatException ex, HttpServletRequest request) {
        String fieldName = getFieldNameFromPath(ex.getPath());
        String message =
                String.format("Значение '%s' недопустимо для поля '%s'", ex.getValue(), fieldName);

        return buildErrorResponse(
                HttpStatus.UNPROCESSABLE_CONTENT,
                ErrorCode.VALIDATION_FAILED,
                "Ошибка формата данных",
                request,
                Map.of("field", fieldName, "error", message));
    }

    private ResponseEntity<ApiError> handleMissingFieldError(
            MismatchedInputException ex, HttpServletRequest request) {
        String fieldName = getFieldNameFromPath(ex.getPath());

        return buildErrorResponse(
                HttpStatus.UNPROCESSABLE_CONTENT,
                ErrorCode.VALIDATION_FAILED,
                "Отсутствует обязательное поле",
                request,
                Map.of(
                        "field",
                        fieldName,
                        "error",
                        "Поле '" + fieldName + "' должно присутствовать в JSON"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResourceFound(
            NoResourceFoundException ex, HttpServletRequest request) {
        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                ErrorCode.NOT_FOUND,
                "Путь не найден: " + request.getMethod() + " " + request.getRequestURI(),
                request,
                null);
    }

    // --- НОВЫЕ КАСТОМНЫЕ ИСКЛЮЧЕНИЯ ---

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleResourceNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {
        return buildErrorResponse(
                HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, ex.getMessage(), request, null);
    }

    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<ApiError> handleResourceConflict(
            ResourceConflictException ex, HttpServletRequest request) {
        return buildErrorResponse(
                HttpStatus.CONFLICT, ErrorCode.CONFLICT, ex.getMessage(), request, null);
    }

    @ExceptionHandler(InvalidExperimentStateException.class)
    public ResponseEntity<ApiError> handleInvalidState(
            InvalidExperimentStateException ex, HttpServletRequest request) {
        return buildErrorResponse(
                HttpStatus.CONFLICT, ErrorCode.INVALID_STATE, ex.getMessage(), request, null);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiError> handleBusinessValidation(
            ValidationException ex, HttpServletRequest request) {
        return buildErrorResponse(
                HttpStatus.UNPROCESSABLE_CONTENT,
                ErrorCode.VALIDATION_FAILED,
                ex.getMessage(),
                request,
                null);
    }

    // --- СТАНДАРТНЫЕ ИСКЛЮЧЕНИЯ SPRING ---

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        return buildErrorResponse(
                HttpStatus.FORBIDDEN,
                ErrorCode.FORBIDDEN,
                "Недостаточно прав для выполнения операции",
                request,
                null);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ValidationError> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        List<FieldError> fieldErrors =
                ex.getConstraintViolations().stream()
                        .map(
                                violation ->
                                        FieldError.builder()
                                                .field(violation.getPropertyPath().toString())
                                                .issue(violation.getMessage())
                                                .rejectedValue(violation.getInvalidValue())
                                                .build())
                        .collect(Collectors.toList());

        ValidationError error = ValidationError.from(request.getRequestURI(), fieldErrors).build();
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationError> handleValidationErrors(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldError> fieldErrors =
                ex.getFieldErrors().stream()
                        .map(
                                err ->
                                        FieldError.builder()
                                                .field(err.getField())
                                                .issue(err.getDefaultMessage())
                                                .rejectedValue(err.getRejectedValue())
                                                .build())
                        .toList();

        ValidationError error = ValidationError.from(request.getRequestURI(), fieldErrors).build();
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleInternalError(Exception ex, HttpServletRequest request) {
        ApiError error =
                ApiError.from(
                                ErrorCode.INTERNAL_SERVER_ERROR,
                                "Внутренняя ошибка сервера",
                                request.getRequestURI())
                        .details(Map.of("original_error", ex.getMessage()))
                        .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    private ResponseEntity<ApiError> buildErrorResponse(
            HttpStatus status,
            ErrorCode code,
            String message,
            HttpServletRequest request,
            Map<String, Object> details) {
        ApiError.ApiErrorBuilder<?, ?> builder =
                ApiError.from(code, message, request.getRequestURI());
        builder.details(details);
        return ResponseEntity.status(status).body(builder.build());
    }

    private String getFieldNameFromPath(List<JacksonException.Reference> path) {
        if (CollectionUtils.isEmpty(path)) {
            return "unknown";
        }

        return path.getFirst().getPropertyName();
    }
}
