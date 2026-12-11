package com.fenglin.springboottest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 注册请求体。
 *
 * <p>校验规则与前端 {@code RegisterView.vue} 保持完全一致，
 * 前端校验只是为了体验（即时提示），后端这一层才是真正的防线。</p>
 *
 * <p>注册方式已由「手机号 + 短信验证码」改为「用户名 + 密码 + 二次确认密码」，
 * 图片验证码由前端页面本地校验（见 {@code yx/src/components/ImageCaptcha.vue}），
 * 因此这里没有验证码字段。</p>
 */
public class RegisterRequest {

    /**
     * 用户名：4-20 位，字母开头，只能包含字母、数字和下划线。
     * <p>首字符限定为字母，可以避免「纯数字用户名」与手机号、用户 ID 混淆。</p>
     */
    @NotBlank(message = "请输入用户名")
    @Pattern(
            regexp = "^[A-Za-z][A-Za-z0-9_]{3,19}$",
            message = "用户名需4—20位，以字母开头，只能包含字母、数字和下划线"
    )
    private String username;

    /**
     * 密码：6-15 位，必须同时包含大写字母、小写字母和数字，且不能有空格。
     * <p>三个前瞻断言分别负责「有大写」「有小写」「有数字」，{@code \S{6,15}} 负责长度与无空格。</p>
     */
    @NotBlank(message = "请输入密码")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)\\S{6,15}$",
            message = "密码长度需为6—15位，且必须包含大写字母、小写字母和数字"
    )
    private String password;

    /** 确认密码，需与 password 一致，一致性在 Service 层校验 */
    @NotBlank(message = "请再次输入密码")
    private String confirmPassword;

    // 注意：注册时不再采集 nickname（游戏内显示名称）。
    // 新账号 nickname 保持 NULL，登录进游戏后由前端弹出「请输入你想要的名称」引导首次设置（免费），
    // 之后的修改走 /api/user/rename，每次消耗 100 钻石。

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
