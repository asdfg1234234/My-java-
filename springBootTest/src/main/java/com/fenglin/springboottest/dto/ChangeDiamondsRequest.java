package com.fenglin.springboottest.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 通用钻石变更请求体，对应 {@code POST /api/user/change-diamonds}。
 *
 * <p>游戏内所有钻石增减统一走这个接口：
 * <ul>
 *   <li>{@code amount > 0}：增加（充值、签到/任务/背包奖励）</li>
 *   <li>{@code amount < 0}：扣减（改名、商城购买、背包消耗）；余额不足时服务端拒绝，不会扣成负数</li>
 * </ul>
 * 扣减用「WHERE diamonds >= 需要扣的数量」做乐观兜底，并发场景也不会超支。</p>
 */
public class ChangeDiamondsRequest {

    /** 用户 ID */
    @NotNull(message = "缺少用户ID")
    private Long userId;

    /**
     * 变更数量：正数为增加，负数为扣减。
     * 约定单次绝对值不超过 100000，正负都允许。
     */
    @NotNull(message = "缺少变更数量")
    @Min(value = -100000, message = "单次变更数量过大")
    @Max(value = 100000, message = "单次变更数量过大")
    private Long amount;

    /** 业务原因（仅用于服务端日志，如 rename / sign-in / task / bag / mall） */
    private String reason;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
