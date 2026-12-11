package com.fenglin.springboottest.controller;

import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.config.SmsCodeProperties;
import com.fenglin.springboottest.dto.ChangeDiamondsRequest;
import com.fenglin.springboottest.dto.LoginRequest;
import com.fenglin.springboottest.dto.RechargeDiamondsRequest;
import com.fenglin.springboottest.dto.RegisterRequest;
import com.fenglin.springboottest.dto.RenameRequest;
import com.fenglin.springboottest.dto.SendCodeRequest;
import com.fenglin.springboottest.service.SmsCodeService;
import com.fenglin.springboottest.service.UserService;
import com.fenglin.springboottest.vo.LoginVO;
import com.fenglin.springboottest.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户注册 / 登录 REST 接口。
 *
 * <p>注册方式：<b>用户名 + 密码 + 二次确认密码</b>（图片验证码由前端本地校验），
 * 前端 Vue 页面的调用点见 {@code yx/src/api/user.js}。</p>
 *
 * <p>接口清单：</p>
 * <table border="1">
 *   <tr><th>方法</th><th>路径</th><th>说明</th></tr>
 *   <tr><td>POST</td><td>/api/user/register</td><td>提交注册（username / password / confirmPassword）</td></tr>
 *   <tr><td>POST</td><td>/api/user/login</td><td>登录（account 传用户名）</td></tr>
 *   <tr><td>GET</td><td>/api/user/check-username</td><td>查询用户名是否已被注册</td></tr>
 *   <tr><td>POST</td><td>/api/user/rename</td><td>设置/修改游戏内名称（首次免费，之后 100 钻石，最长 7 字）</td></tr>
 *   <tr><td>POST</td><td>/api/user/recharge-diamonds</td><td>钻石充值（演示，同步充值中心模拟订单）</td></tr>
 *   <tr><td>POST</td><td>/api/user/send-code</td><td>短信验证码（注册流程已不使用，保留备用）</td></tr>
 * </table>
 */
@RestController
@RequestMapping("/api/user")
public class UserApiController {

    private final UserService userService;
    private final SmsCodeService smsCodeService;
    private final SmsCodeProperties smsProperties;

    public UserApiController(UserService userService,
                             SmsCodeService smsCodeService,
                             SmsCodeProperties smsProperties) {
        this.userService = userService;
        this.smsCodeService = smsCodeService;
        this.smsProperties = smsProperties;
    }

    /**
     * 获取短信验证码。
     *
     * <p><b>注意：当前注册流程已改为「用户名 + 密码 + 图片验证码」，不再需要短信验证码。</b>
     * 这个接口连同 {@link SmsCodeService} 一起保留备用（比如以后要做手机号绑定、找回密码）。</p>
     *
     * <p>本项目未接入真实短信通道，验证码只存在服务端内存中。
     * 当 {@code app.sms.echo-code=true}（开发环境默认）时，
     * 响应里会带一个 {@code devCode} 字段把验证码回显出来，方便本地自测。</p>
     */
    @PostMapping("/send-code")
    public Result<Map<String, Object>> sendCode(@Valid @RequestBody SendCodeRequest request) {
        String phone = request.getPhone().trim();
        String code = smsCodeService.issue(phone);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("phone", phone);
        data.put("expireSeconds", smsProperties.getExpireSeconds());
        if (smsProperties.isEchoCode()) {
            data.put("devCode", code);
        }
        return Result.success("验证码已发送", data);
    }

    /**
     * 提交注册。
     *
     * <p>请求体（JSON）：</p>
     * <pre>
     * {
     *   "username": "huanjing01",
     *   "password": "Abc12345",
     *   "confirmPassword": "Abc12345",
     *   "nickname": "可选，不传则用用户名兜底"
     * }
     * </pre>
     */
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterRequest request) {
        UserVO user = userService.register(request);
        return Result.success("注册成功", user);
    }

    /**
     * 登录。account 传用户名即可（老数据仍可用昵称或原手机号登录，见 UserServiceImpl#login）。
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        LoginVO loginVO = userService.login(request);
        return Result.success("登录成功", loginVO);
    }

    /**
     * 查询用户名是否已被注册，供注册页做实时提示。
     */
    @GetMapping("/check-username")
    public Result<Map<String, Object>> checkUsername(@RequestParam("username") String username) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("username", username);
        data.put("registered", userService.isUsernameRegistered(username));
        return Result.success(data);
    }

    /**
     * 设置 / 修改游戏内显示名称（首页左上角）。
     *
     * <p>请求体（JSON）：</p>
     * <pre>{ "userId": 3, "nickname": "夜刃" }</pre>
     *
     * <p>规则：</p>
     * <ul>
     *   <li>名称最长 7 个字</li>
     *   <li>新账号（nickname 为 NULL）首次设置免费，进游戏后弹「请输入你想要的名称」</li>
     *   <li>之后每次修改消耗 100 钻石，余额不足返回 400 +「钻石不足」提示</li>
     * </ul>
     */
    @PostMapping("/rename")
    public Result<UserVO> rename(@Valid @RequestBody RenameRequest request) {
        UserVO user = userService.renameNickname(request.getUserId(), request.getNickname());
        return Result.success("名称已更新", user);
    }

    /**
     * 钻石充值（演示）。把前端「充值中心」的模拟充值同步进数据库，
     * 让改名扣钻有数据来源。生产环境请替换为真实支付回调。
     */
    @PostMapping("/recharge-diamonds")
    public Result<UserVO> rechargeDiamonds(@Valid @RequestBody RechargeDiamondsRequest request) {
        UserVO user = userService.addDiamonds(request.getUserId(), request.getAmount());
        return Result.success("充值成功（演示）", user);
    }

    /**
     * 通用钻石变更（游戏内增减统一入口）。
     *
     * <p>请求体（JSON）：</p>
     * <pre>{ "userId": 3, "amount": -100, "reason": "rename" }</pre>
     * <ul>
     *   <li>{@code amount > 0}：增加（签到 / 任务 / 背包奖励 / 充值）</li>
     *   <li>{@code amount < 0}：扣减（改名 / 商城购买 / 背包消耗），余额不足返回 400</li>
     * </ul>
     * 返回变更后的用户信息，前端据此同步大厅钻石 HUD。
     */
    @PostMapping("/change-diamonds")
    public Result<UserVO> changeDiamonds(@Valid @RequestBody ChangeDiamondsRequest request) {
        UserVO user = userService.changeDiamonds(
                request.getUserId(), request.getAmount(), request.getReason());
        return Result.success("钻石已更新", user);
    }
}
