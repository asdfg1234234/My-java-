package com.fenglin.springboottest.common;

/**
 * 业务异常。
 *
 * <p>Service 层遇到「用户名已注册」「账号密码错误」这类可预期的业务问题时抛出，
 * 由 {@code GlobalExceptionHandler} 统一转换成标准响应体，避免到处写 if-else 拼返回值。</p>
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int code;

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    public int getCode() {
        return code;
    }
}
