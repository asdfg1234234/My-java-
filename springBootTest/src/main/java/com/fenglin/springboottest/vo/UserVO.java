package com.fenglin.springboottest.vo;

import com.fenglin.springboottest.entity.User;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 返回给前端的用户信息。
 *
 * <p>刻意<b>不</b>包含 password、smsCode 等敏感字段，
 * 避免实体类直接透出到接口响应里。</p>
 */
public class UserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 用户名（登录账号） */
    private String username;
    /** 手机号，已脱敏；当前注册流程不采集，老数据才有值 */
    private String phone;
    /** 游戏内显示名称（首页左上角）；NULL=未设置，前端据此弹出「请输入你想要的名称」 */
    private String nickname;
    /** 钻石余额（改名一次消耗 100） */
    private Long diamonds;
    /** 累计改名次数（不含首次设置） */
    private Integer nicknameChangeCount;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime lastLoginTime;

    /** 实体转 VO，顺便把手机号做一次脱敏（138****1234） */
    public static UserVO from(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setPhone(maskPhone(user.getPhone()));
        vo.setNickname(user.getNickname());
        vo.setDiamonds(user.getDiamonds());
        vo.setNicknameChangeCount(user.getNicknameChangeCount());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        vo.setLastLoginTime(user.getLastLoginTime());
        return vo;
    }

    private static String maskPhone(String phone) {
        if (phone == null || phone.length() != 11) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public Long getDiamonds() {
        return diamonds;
    }

    public void setDiamonds(Long diamonds) {
        this.diamonds = diamonds;
    }

    public Integer getNicknameChangeCount() {
        return nicknameChangeCount;
    }

    public void setNicknameChangeCount(Integer nicknameChangeCount) {
        this.nicknameChangeCount = nicknameChangeCount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getLastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(LocalDateTime lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }
}
