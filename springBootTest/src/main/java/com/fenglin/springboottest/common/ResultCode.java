package com.fenglin.springboottest.common;

/**
 * 统一业务状态码。
 *
 * <p>这里的 {@code code} 同时被当作 HTTP 状态码使用，前端只需判断
 * {@code code == 200} 即视为成功，失败时直接展示 {@code message}。</p>
 */
public enum ResultCode {

    /** 成功 */
    SUCCESS(200, "操作成功"),

    /** 参数校验不通过 */
    BAD_REQUEST(400, "请求参数有误"),

    /** 账号或密码错误 */
    UNAUTHORIZED(401, "账号或密码错误"),

    /** 账号被禁用 */
    ACCOUNT_DISABLED(403, "账号已被禁用"),

    /** 用户名已被注册 */
    USERNAME_EXISTS(409, "该用户名已被注册"),

    /** 短信验证码错误或已过期（同样是 400，靠 message 区分具体原因；当前注册流程已不使用） */
    SMS_CODE_ERROR(400, "验证码错误或已过期"),

    /** 服务器内部错误 */
    SERVER_ERROR(500, "服务器内部错误，请稍后重试");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
