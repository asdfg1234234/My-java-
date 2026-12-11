package com.fenglin.springboottest.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 游戏存档上报请求体，对应 {@code POST /api/game/state}。
 *
 * <p>前端把整个 gameData 存档序列化成 JSON 字符串上报，服务端原样存入 t_game_state。
 * 钻石余额仍以 t_user.diamonds 为准，存档里的钻石仅作展示，加载时会被数据库值覆盖。</p>
 */
public class GameStateRequest {

    /** 用户 ID（t_user.id） */
    @NotNull(message = "缺少用户ID")
    private Long userId;

    /** 游戏存档 JSON 字符串 */
    @NotNull(message = "缺少存档内容")
    private String stateJson;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getStateJson() {
        return stateJson;
    }

    public void setStateJson(String stateJson) {
        this.stateJson = stateJson;
    }
}
