package com.fenglin.springboottest.controller;

import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.dto.GameStateRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 游戏存档跨设备同步接口。
 *
 * <p>存档整包存进 {@code t_game_state.state_json}（LONGTEXT），一个用户一条记录，
 * 用 {@code INSERT ... ON DUPLICATE KEY UPDATE} 实现幂等上报。
 * 钻石余额权威来源仍是 {@code t_user.diamonds}——加载时一并带回，前端据此覆盖存档里的展示值。</p>
 *
 * <table border="1">
 *   <tr><th>方法</th><th>路径</th><th>说明</th></tr>
 *   <tr><td>GET</td><td>/api/game/state?userId=3</td><td>拉取存档（含数据库权威钻石余额）</td></tr>
 *   <tr><td>POST</td><td>/api/game/state</td><td>上报存档（整包覆盖）</td></tr>
 * </table>
 */
@RestController
@RequestMapping("/api/game")
public class GameStateController {

    private static final Logger log = LoggerFactory.getLogger(GameStateController.class);

    private final JdbcTemplate jdbc;

    public GameStateController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 拉取存档：返回 stateJson（首次可能为空串）与数据库钻石余额 */
    @GetMapping("/state")
    public Result<Map<String, Object>> load(@RequestParam("userId") Long userId) {
        List<String> rows = jdbc.queryForList(
                "SELECT state_json FROM t_game_state WHERE user_id = ?", String.class, userId);
        String stateJson = rows.isEmpty() ? "" : rows.get(0);

        Long diamonds = null;
        try {
            List<Long> dr = jdbc.queryForList(
                    "SELECT diamonds FROM t_user WHERE id = ?", Long.class, userId);
            if (!dr.isEmpty()) diamonds = dr.get(0);
        } catch (Exception ignored) {
            // 用户不存在等情况， diamonds 保持 null，前端按本地值处理
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", userId);
        data.put("stateJson", stateJson);
        data.put("diamonds", diamonds);
        data.put("hasSave", !stateJson.isEmpty());
        return Result.success("存档已加载", data);
    }

    /** 上报存档：整包覆盖，幂等 */
    @PostMapping("/state")
    public Result<Map<String, Object>> save(@Valid @RequestBody GameStateRequest request) {
        jdbc.update(
                "INSERT INTO t_game_state (user_id, state_json) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE state_json = VALUES(state_json)",
                request.getUserId(), request.getStateJson());
        log.info("游戏存档上报: userId={}, bytes={}", request.getUserId(),
                request.getStateJson() == null ? 0 : request.getStateJson().length());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", request.getUserId());
        return Result.success("存档已保存", data);
    }
}
