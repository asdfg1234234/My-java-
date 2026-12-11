package com.fenglin.springboottest.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 原有的 Thymeleaf 页面控制器（还原）。
 *
 * <p>改造前 {@code src/main/java} 为空，从 {@code target/} 里的编译产物可以看到
 * 原始类存在 {@code toLogin / login / toIndex / test} 四个方法，
 * 且依赖 {@code Environment}。这里按原样还原，保证 {@code static/index.html}
 * 上的「登录」链接（{@code /user/to_login}）依旧可用，不破坏已有功能。</p>
 *
 * <p>新的注册/登录能力走 REST 接口，见 {@link UserApiController}，
 * 请求路径前缀为 {@code /api/user}，与这里不冲突。</p>
 */
@Controller
@RequestMapping("/user")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final Environment environment;

    public UserController(Environment environment) {
        this.environment = environment;
    }

    /** 跳转到登录页（templates/user/login.html） */
    @GetMapping("/to_login")
    public String toLogin() {
        return "user/login";
    }

    /**
     * 处理登录页表单提交。
     *
     * <p>注意：这是老页面的表单登录，只做演示，并没有接数据库校验。
     * 真实校验逻辑在 {@code /api/user/login}。</p>
     */
    @PostMapping("/login")
    public String login(@RequestParam(value = "username", required = false) String username,
                        @RequestParam(value = "password", required = false) String password,
                        Model model) {
        log.info("收到 MVC 表单登录请求: username={}", username);
        model.addAttribute("username", username);
        return "redirect:/user/to_login";
    }

    /** 跳转到静态首页 */
    @GetMapping("/toIndex")
    public String toIndex() {
        return "redirect:/index.html";
    }

    /** 简单的健康检查/环境自检接口 */
    @GetMapping("/test")
    @ResponseBody
    public String test() {
        String profiles = environment.getActiveProfiles().length == 0
                ? "default"
                : String.join(",", environment.getActiveProfiles());
        return "springBootTest 运行正常，当前 profile = " + profiles
                + "，端口 = " + environment.getProperty("server.port");
    }
}
