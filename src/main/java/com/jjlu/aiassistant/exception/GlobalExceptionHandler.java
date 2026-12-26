package com.jjlu.aiassistant.exception;

import com.jjlu.aiassistant.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<String>> handleBusiness(BusinessException e) {
        return error(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<String>> invalidBody() {
        return error(HttpStatus.BAD_REQUEST, "请求内容格式错误");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<String>> handle(Exception e) {
        log.error("请求处理失败", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "系统异常");
    }

    private ResponseEntity<Result<String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Result.error(status.value(), message));
    }
}
