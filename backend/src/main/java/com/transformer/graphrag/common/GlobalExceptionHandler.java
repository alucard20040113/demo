package com.transformer.graphrag.common;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(IllegalArgumentException ex) {
        log.error("Illegal argument exception captured.", ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody(400, "\u8bf7\u6c42\u53c2\u6570\u9519\u8bef: " + safeMessage(ex.getMessage(), "\u8bf7\u68c0\u67e5\u8f93\u5165\u53c2\u6570")));
    }

    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            BindException.class,
            ConstraintViolationException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<Map<String, Object>> handleBadRequest(Exception ex) {
        log.error("Request validation exception captured.", ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody(400, "\u8bf7\u6c42\u53c2\u6570\u9519\u8bef: " + extractBadRequestMessage(ex)));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessException(BusinessException ex) {
        log.error("Business exception captured.", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(buildBody(500, "\u7cfb\u7edf\u5185\u90e8\u9519\u8bef: " + safeMessage(ex.getMessage(), "\u4e1a\u52a1\u5904\u7406\u5931\u8d25")));
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<Map<String, Object>> handleNotFound(Exception ex) {
        log.error("No handler/resource exception captured.", ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(buildBody(404, "\u8bf7\u6c42\u8d44\u6e90\u4e0d\u5b58\u5728: \u8bf7\u68c0\u67e5\u63a5\u53e3\u5730\u5740\u662f\u5426\u6b63\u786e"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(Exception ex) {
        log.error("Unhandled system exception captured.", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(buildBody(500, "\u7cfb\u7edf\u5185\u90e8\u9519\u8bef: \u670d\u52a1\u6682\u65f6\u4e0d\u53ef\u7528\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5"));
    }

    private Map<String, Object> buildBody(int code, String msg) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("msg", msg);
        body.put("data", null);
        return body;
    }

    private String extractBadRequestMessage(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException methodArgumentNotValidException
                && methodArgumentNotValidException.getBindingResult().getFieldError() != null) {
            return safeMessage(
                    methodArgumentNotValidException.getBindingResult().getFieldError().getDefaultMessage(),
                    "\u8bf7\u68c0\u67e5\u63d0\u4ea4\u5185\u5bb9"
            );
        }

        if (ex instanceof BindException bindException && bindException.getFieldError() != null) {
            return safeMessage(bindException.getFieldError().getDefaultMessage(), "\u8bf7\u68c0\u67e5\u63d0\u4ea4\u5185\u5bb9");
        }

        if (ex instanceof ConstraintViolationException constraintViolationException
                && !constraintViolationException.getConstraintViolations().isEmpty()) {
            return safeMessage(
                    constraintViolationException.getConstraintViolations().iterator().next().getMessage(),
                    "\u8bf7\u68c0\u67e5\u8bf7\u6c42\u5185\u5bb9"
            );
        }

        if (ex instanceof HttpMessageNotReadableException) {
            return "\u8bf7\u6c42\u4f53\u683c\u5f0f\u4e0d\u6b63\u786e";
        }

        return "\u8bf7\u68c0\u67e5\u8f93\u5165\u53c2\u6570";
    }

    private String safeMessage(String message, String fallback) {
        if (message == null || message.isBlank()) {
            return fallback;
        }

        String normalized = message.replace("\r", " ").replace("\n", " ").trim();
        if (normalized.isEmpty()) {
            return fallback;
        }

        if (normalized.length() > 120) {
            return normalized.substring(0, 120) + "...";
        }
        return normalized;
    }
}
