package com.fenglin.springboottest.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 跨域配置。
 *
 * <p>前端的 Vue 开发服务器跑在 {@code 192.168.68.24:5173}，后端在 {@code 8081}，
 * 属于跨域请求。开发阶段已经通过 Vite 的 proxy 把 {@code /api} 转发到后端
 * （同源，其实用不到 CORS），这里再放开一层是为了方便直接打开
 * {@code dist} 静态包或用其他工具（如 Postman、手机、局域网其他电脑）联调时不至于被拦。</p>
 *
 * <p>注意：这里允许本地回环地址和局域网 IP 192.168.68.24，生产环境请改成真实的域名白名单。</p>
 */
@Configuration
public class WebCorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*", "http://192.168.68.24:*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
