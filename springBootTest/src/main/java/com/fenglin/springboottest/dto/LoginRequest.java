package com.fenglin.springboottest.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求体。
 *
 * <p>{@code account} 传用户名即可（前端登录页只采集用户名 + 密码）。
 * 为了兼容老数据，Service 层会先按用户名查，查不到再按昵称查一次。</p>
 */
public class LoginRequest {

    /** 登录账号：用户名，或老用户的昵称 */
    @NotBlank(message = "请输入用户名")
    private String account;

    @NotBlank(message = "请输入密码")
    private String password;

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
