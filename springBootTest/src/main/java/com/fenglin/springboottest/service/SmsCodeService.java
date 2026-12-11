package com.fenglin.springboottest.service;

import com.fenglin.springboottest.config.SmsCodeProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 短信验证码服务（内存实现）。
 *
 * <p>用 {@link ConcurrentHashMap} 保存「手机号 → 验证码 + 过期时间」。
 * 适合本地开发/教学演示；如果要部署到多实例或需要验证码持久化，
 * 应该换成 Redis，并把手机号作为 key 设置 TTL。</p>
 *
 * <p>验证码为一次性使用：校验成功后立即从缓存中移除，防止同一个验证码被重复提交。</p>
 */
@Service
public class SmsCodeService {

    private static final Logger log = LoggerFactory.getLogger(SmsCodeService.class);

    private final Map<String, CodeEntry> store = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final SmsCodeProperties properties;

    /** 上次清理过期数据的时间戳，避免每次请求都全量扫描 */
    private volatile long lastCleanAt = System.currentTimeMillis();

    /** 清理间隔：1 分钟 */
    private static final long CLEAN_INTERVAL_MS = 60_000L;

    public SmsCodeService(SmsCodeProperties properties) {
        this.properties = properties;
    }

    /**
     * 为指定手机号生成并缓存一个 4 位数字验证码。
     *
     * @return 生成的验证码明文（用于日志/开发环境回显）
     */
    public String issue(String phone) {
        cleanUpIfNeeded();
        // 1000 ~ 9999，固定 4 位，与前端 maxlength=6 / 正则 \d{4,6} 兼容
        String code = String.valueOf(1000 + random.nextInt(9000));
        long expireAt = System.currentTimeMillis() + properties.getExpireSeconds() * 1000L;
        store.put(phone, new CodeEntry(code, expireAt));
        log.info("已为手机号 {} 生成验证码，有效期 {} 秒", mask(phone), properties.getExpireSeconds());
        return code;
    }

    /**
     * 校验验证码。校验通过后该验证码立即失效。
     *
     * @return true 表示验证码正确且未过期
     */
    public boolean verify(String phone, String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        CodeEntry entry = store.get(phone);
        if (entry == null) {
            return false;
        }
        if (System.currentTimeMillis() > entry.expireAt) {
            store.remove(phone);
            return false;
        }
        if (!entry.code.equals(code.trim())) {
            return false;
        }
        store.remove(phone);
        return true;
    }

    /** 惰性清理：只有当距上次清理超过 1 分钟时才真正扫描一次 */
    private void cleanUpIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastCleanAt < CLEAN_INTERVAL_MS) {
            return;
        }
        lastCleanAt = now;
        Iterator<Map.Entry<String, CodeEntry>> it = store.entrySet().iterator();
        while (it.hasNext()) {
            if (now > it.next().getValue().expireAt) {
                it.remove();
            }
        }
    }

    private String mask(String phone) {
        return phone != null && phone.length() == 11
                ? phone.substring(0, 3) + "****" + phone.substring(7)
                : phone;
    }

    /** 验证码 + 过期时间戳 */
    private static final class CodeEntry {
        private final String code;
        private final long expireAt;

        private CodeEntry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
