package com.fenglin.springboottest.config;

import com.fenglin.springboottest.common.BusinessException;
import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.common.ResultCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器。
 *
 * <p>把各类异常统一收敛成 {@link Result} 结构，同时尽量返回语义正确的 HTTP 状态码，
 * 这样前端既能按 HTTP 状态排查问题，也能直接读 body 里的 message 做提示。</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 可预期的业务异常：用户名已注册、密码不一致、账号密码错误等。
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
        return build(e.getCode(), e.getMessage());
    }

    /**
     * {@code @Valid} 参数校验失败。取第一条校验错误信息返回，避免前端收到一长串。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse(ResultCode.BAD_REQUEST.getMessage());
        log.warn("参数校验失败: {}", message);
        return build(ResultCode.BAD_REQUEST.getCode(), message);
    }

    /**
     * 数据库中唯一索引冲突。
     *
     * <p>Service 层已经查过一次用户名，但「查询—插入」之间存在并发窗口；
     * 这里承接 {@code t_user.uk_username} 唯一索引抛出的异常，作为最后一道并发兜底。</p>
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Result<Void>> handleDuplicateKeyException(DuplicateKeyException e) {
        log.warn("唯一索引冲突: {}", e.getMessage());
        return build(ResultCode.USERNAME_EXISTS.getCode(), ResultCode.USERNAME_EXISTS.getMessage());
    }

    /**
     * 兜底异常。不向前端暴露堆栈细节，只记录到日志。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(Exception e) {
        log.error("系统异常", e);
        return build(ResultCode.SERVER_ERROR.getCode(), ResultCode.SERVER_ERROR.getMessage());
    }

    private ResponseEntity<Result<Void>> build(int code, String message) {
        HttpStatus status = HttpStatus.resolve(code);
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return ResponseEntity.status(status).body(Result.fail(code, message));
    }
}
