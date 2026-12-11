package com.fenglin.springboottest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 修改游戏内显示名称（首页左上角）的请求体。
 *
 * <p>对应接口 {@code POST /api/user/rename}。</p>
 *
 * <p>规则：</p>
 * <ul>
 *   <li>名称最长 7 个字（{@code @Size} 按字符数计，与数据库 {@code varchar(7)} 对齐，
 *       Service 层还有一道长度校验兜底）</li>
 *   <li>首次设置（数据库里 nickname 为 NULL 的新账号）免费；
 *       之后的每次修改消耗 100 钻石，由 Service 层扣减</li>
 * </ul>
 */
public class RenameRequest {

    /** 要改名的用户 ID（登录接口返回的 user.id） */
    @NotNull(message = "缺少用户ID")
    private Long userId;

    /** 新名称：1-7 个字符/汉字 */
    @NotBlank(message = "请输入你想要的名称")
    @Size(max = 7, message = "名称最长 7 个字")
    private String nickname;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }
}
