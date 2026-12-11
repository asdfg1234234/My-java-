package com.fenglin.springboottest.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.fenglin.springboottest.dto.LoginRequest;
import com.fenglin.springboottest.dto.RegisterRequest;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.vo.LoginVO;
import com.fenglin.springboottest.vo.UserVO;

/**
 * 用户业务接口。
 */
public interface UserService extends IService<User> {

    /**
     * 用户注册：校验两次密码一致性、用户名是否已占用，然后落库。
     *
     * @return 注册成功的用户信息（已脱敏）
     */
    UserVO register(RegisterRequest request);

    /**
     * 用户登录。account 传用户名（兼容老数据的昵称）。
     *
     * @return 登录凭证 + 用户信息
     */
    LoginVO login(LoginRequest request);

    /**
     * 判断用户名是否已经被注册。
     */
    boolean isUsernameRegistered(String username);

    /**
     * 设置 / 修改游戏内显示名称（首页左上角）。
     *
     * <p>规则：最长 7 个字；首次设置（nickname 为 NULL 的新账号）免费，
     * 之后每次修改消耗 {@code UserServiceImpl.RENAME_COST}（100）钻石。</p>
     *
     * @param userId   用户 ID
     * @param nickname 新名称
     * @return 更新后的用户信息（含最新钻石余额）
     */
    UserVO renameNickname(Long userId, String nickname);

    /**
     * 钻石充值（演示接口）：给指定用户加钻石。
     *
     * <p>仅供前端「充值中心（演示）」把模拟充值同步到数据库，
     * 让改名扣钻有数据来源。生产环境请替换为真实的支付回调。</p>
     */
    UserVO addDiamonds(Long userId, long amount);

    /**
     * 通用钻石变更：正数增加、负数扣减。
     *
     * <p>游戏内改名、商城购买、签到/任务/背包奖励统一走这里，保证钻石余额以数据库为准。
     * 扣减时用「WHERE diamonds &gt;= 需扣数量」乐观兜底，余额不足抛业务异常，不会扣成负数。</p>
     *
     * @param userId 用户 ID
     * @param amount 变更量（正=加，负=扣）
     * @param reason 业务原因（仅日志用）
     * @return 变更后的用户信息（含最新钻石余额）
     */
    UserVO changeDiamonds(Long userId, long amount, String reason);
}
