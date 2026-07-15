package com.talksns.common.handler;

import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.common.Result;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Map<Integer, HttpStatus> STATUS_MAP = Map.of(
            ErrorCode.PARAM_INVALID_CODE, HttpStatus.BAD_REQUEST,
            ErrorCode.UNAUTHORIZED_CODE, HttpStatus.UNAUTHORIZED,
            ErrorCode.FORBIDDEN_CODE, HttpStatus.FORBIDDEN,
            ErrorCode.NOT_FOUND_CODE, HttpStatus.NOT_FOUND,
            ErrorCode.CONFLICT_CODE, HttpStatus.CONFLICT,
            ErrorCode.TOO_MANY_REQUESTS_CODE, HttpStatus.TOO_MANY_REQUESTS,
            ErrorCode.INTERNAL_ERROR_CODE, HttpStatus.INTERNAL_SERVER_ERROR
    );

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusinessException(BusinessException ex) {
        HttpStatus status = STATUS_MAP.getOrDefault(ex.getCode(), HttpStatus.INTERNAL_SERVER_ERROR);
        return ResponseEntity.status(status).body(Result.fail(ex.getCode(), ex.getMessage()));
    }

    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            BindException.class,
            ConstraintViolationException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<Result<Void>> handleValidationException(Exception ex) {
        String message = ErrorCode.PARAM_INVALID.getMessage();

        if (ex instanceof MethodArgumentNotValidException validException) {
            message = validException.getBindingResult().getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage())
                    .collect(Collectors.joining("; "));
        } else if (ex instanceof BindException bindException) {
            message = bindException.getBindingResult().getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage())
                    .collect(Collectors.joining("; "));
        } else if (ex instanceof ConstraintViolationException violationException) {
            message = violationException.getConstraintViolations().stream()
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .collect(Collectors.joining("; "));
        } else if (ex instanceof HttpMessageNotReadableException) {
            message = "请求体格式错误";
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(ErrorCode.PARAM_INVALID, message));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<Void>> handleNoResourceFoundException(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Result.fail(ErrorCode.NOT_FOUND, ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(ErrorCode.INTERNAL_ERROR));
    }
}