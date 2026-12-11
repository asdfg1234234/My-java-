package com.fenglin.springboottest.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 短信验证码相关配置，对应配置文件中的 {@code app.sms.*}。
 *
 * <p>本项目没有接入真实短信通道（阿里云/腾讯云 SMS），验证码只在服务端内存里生成与校验。
 * 因此保留了 {@code echo-code} 开关：开发时把生成的验证码直接回显在响应里，
 * 方便本地自测；上线前必须置为 {@code false}。</p>
 */
@Component
@ConfigurationProperties(prefix = "app.sms")
public class SmsCodeProperties {

    /** 是否启用验证码校验。置为 false 时注册接口只校验验证码格式，不校验内容 */
    private boolean enabled = true;

    /** 验证码有效期（秒） */
    private int expireSeconds = 300;

    /** 是否在「获取验证码」的响应体里回显验证码（仅供开发自测，生产必须关闭） */
    private boolean echoCode = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getExpireSeconds() {
        return expireSeconds;
    }

    public void setExpireSeconds(int expireSeconds) {
        this.expireSeconds = expireSeconds;
    }

    public boolean isEchoCode() {
        return echoCode;
    }

    public void setEchoCode(boolean echoCode) {
        this.echoCode = echoCode;
    }
}
