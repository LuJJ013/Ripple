package com.jjlu.aiassistant.exception;

import com.jjlu.aiassistant.common.Result;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 处理业务异常
    @ExceptionHandler(BusinessException.class)
    public Result<String> handleBusiness(
            BusinessException e){

        e.printStackTrace();
        return Result.error(
                e.getMessage()
        );
    }

    // 处理系统异常
    @ExceptionHandler(Exception.class)
    public Result<String> handle(
            Exception e){

        e.printStackTrace();

        return Result.error(
                "系统异常"
        );
    }
}