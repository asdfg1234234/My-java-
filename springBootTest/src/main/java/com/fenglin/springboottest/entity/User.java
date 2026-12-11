package com.fenglin.springboottest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户实体，对应数据库表 {@code t_user}。
 *
 * <p>字段名是驼峰，数据库列名是下划线，依靠 {@code map-underscore-to-camel-case=true} 自动映射，
 * 因此不需要逐个写 {@code @TableField}。</p>
 *
 * <p>登录账号是 {@code username}（唯一索引 {@code uk_username}）。
 * {@code phone} 现在允许为空：注册流程已改为「用户名 + 密码 + 图片验证码」，不再采集手机号，
 * 老数据里的手机号保留着，后续要做手机号绑定时可以直接复用这一列。</p>
 *
 * <p>关于 {@code deleted} 字段：这里刻意<b>没有</b>使用 MyBatis-Plus 的 {@code @TableLogic}。
 * 因为 {@code t_user} 上有用户名唯一索引，如果启用逻辑删除，
 * 「已逻辑删除的用户名」会被查询条件过滤掉、却又占着唯一索引，
 * 会导致重复注册时报出「已注册」的诡异提示。保持它为普通字段，行为更可预期。</p>
 */
@TableName("t_user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键，数据库自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户名，同时作为登录账号（唯一索引 uk_username） */
    private String username;

    /** 手机号（可空，当前注册流程不采集，留给后续手机号绑定） */
    private String phone;

    /** 登录密码（按需求明文存储） */
    private String password;

    /** 游戏内显示名称（首页左上角）。NULL=未设置，新账号登录后由前端弹出「请输入你想要的名称」；最多 7 个字 */
    private String nickname;

    /** 钻石余额：修改名称一次消耗 100（首次设置名称不扣） */
    private Long diamonds;

    /** 累计改名次数（不含首次设置） */
    private Integer nicknameChangeCount;

    /** 历史字段：注册时使用的短信验证码留痕（当前注册流程已不再使用） */
    private String smsCode;

    /** 账号状态：1-正常，0-禁用 */
    private Integer status;

    /** 最后登录时间 */
    private LocalDateTime lastLoginTime;

    /** 注册时间（由数据库默认值 CURRENT_TIMESTAMP 填充） */
    private LocalDateTime createTime;

    /** 更新时间（由数据库 ON UPDATE CURRENT_TIMESTAMP 维护） */
    private LocalDateTime updateTime;

    /** 逻辑删除标记：0-未删除，1-已删除（当前仅保留字段，未启用逻辑删除） */
    private Integer deleted;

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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

    public String getSmsCode() {
        return smsCode;
    }

    public void setSmsCode(String smsCode) {
        this.smsCode = smsCode;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getLastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(LocalDateTime lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
