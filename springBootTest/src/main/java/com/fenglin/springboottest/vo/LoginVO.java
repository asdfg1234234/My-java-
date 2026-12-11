package com.fenglin.springboottest.vo;

import java.io.Serializable;

/**
 * 登录成功后的返回结果。
 */
public class LoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 登录凭证。
     *
     * <p>注意：当前只是随机生成的占位 token，<b>没有</b>签名也没有有效期校验机制，
     * 仅用于演示「登录成功后前端可以把登录态存起来」这一流程。
     * 如果要上生产，请替换为 JWT 或 Spring Security / Sa-Token 等成熟方案。</p>
     */
    private String token;

    /** 登录成功的用户信息 */
    private UserVO user;

    public LoginVO() {
    }

    public LoginVO(String token, UserVO user) {
        this.token = token;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public UserVO getUser() {
        return user;
    }

    public void setUser(UserVO user) {
        this.user = user;
    }
}
