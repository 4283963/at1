package com.push.exception;

import com.push.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RedisConnectionFailureException.class)
    public ApiResponse<String> handleRedisConnectionFailure(RedisConnectionFailureException e) {
        logger.error("Redis连接失败异常", e);
        return ApiResponse.fail(503, "Redis服务暂时不可用，请稍后重试");
    }

    @ExceptionHandler(QueryTimeoutException.class)
    public ApiResponse<String> handleQueryTimeout(QueryTimeoutException e) {
        logger.error("Redis查询超时异常", e);
        return ApiResponse.fail(504, "Redis查询超时，请稍后重试");
    }

    @ExceptionHandler(DataAccessException.class)
    public ApiResponse<String> handleDataAccessException(DataAccessException e) {
        logger.error("数据访问异常", e);
        return ApiResponse.fail(500, "数据访问异常，请稍后重试");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<String> handleValidationException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        logger.warn("参数校验失败: {}", message);
        return ApiResponse.fail(400, message);
    }

    @ExceptionHandler(BindException.class)
    public ApiResponse<String> handleBindException(BindException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        logger.warn("参数绑定失败: {}", message);
        return ApiResponse.fail(400, message);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ApiResponse<String> handleIllegalArgumentException(IllegalArgumentException e) {
        logger.warn("非法参数异常: {}", e.getMessage());
        return ApiResponse.fail(400, e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<String> handleException(Exception e) {
        logger.error("系统异常", e);
        return ApiResponse.fail(500, "系统异常，请稍后重试");
    }
}
