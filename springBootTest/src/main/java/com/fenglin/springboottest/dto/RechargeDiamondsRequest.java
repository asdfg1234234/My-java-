package com.fenglin.springboottest.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 钻石充值（演示）请求体，对应 {@code POST /api/user/recharge-diamonds}。
 *
 * <p>仅供前端「充值中心（演示）」把模拟充值同步到数据库，
 * 让改名扣钻（每次 100）有数据来源。生产环境请替换为真实支付回调。</p>
 */
public class RechargeDiamondsRequest {

    /** 用户 ID */
    @NotNull(message = "缺少用户ID")
    private Long userId;

    /** 充值钻石数（1 元 = 10 钻石，档位见前端 DIAMOND_PACKS） */
    @NotNull(message = "缺少充值数量")
    @Min(value = 1, message = "充值数量必须为正数")
    @Max(value = 100000, message = "单次充值数量过大")
    private Long amount;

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
}
