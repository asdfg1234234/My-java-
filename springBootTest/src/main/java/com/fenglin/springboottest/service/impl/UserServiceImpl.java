package com.fenglin.springboottest.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fenglin.springboottest.common.BusinessException;
import com.fenglin.springboottest.common.ResultCode;
import com.fenglin.springboottest.dto.LoginRequest;
import com.fenglin.springboottest.dto.RegisterRequest;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.mapper.UserMapper;
import com.fenglin.springboottest.service.UserService;
import com.fenglin.springboottest.vo.LoginVO;
import com.fenglin.springboottest.vo.UserVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 用户业务实现。
 *
 * <p>继承 {@link ServiceImpl} 后即可直接使用 {@code save / getOne / updateById} 等方法，
 * 无需自己注入 Mapper。</p>
 *
 * <p>注册方式已由「手机号 + 短信验证码」改为「用户名 + 密码 + 二次确认密码」，
 * 与前端 {@code yx/src/views/RegisterView.vue} 对齐。</p>
 *
 * <p>游戏内显示名称（nickname）与登录账号（username）彻底解耦：</p>
 * <ul>
 *   <li>注册时<b>不</b>写 nickname，保持 NULL；新账号登录进游戏后由前端弹出「请输入你想要的名称」</li>
 *   <li>首次设置名称免费；之后每次改名消耗 {@link #RENAME_COST} 钻石</li>
 * </ul>
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    /** 修改名称一次消耗的钻石数（首次设置不消耗） */
    public static final long RENAME_COST = 100L;

    /** 名称最大长度（字符/汉字），与数据库 varchar(7) 对齐 */
    private static final int NICKNAME_MAX_LEN = 7;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(RegisterRequest request) {
        String username = request.getUsername().trim();
        String password = request.getPassword();

        // 1. 两次密码必须一致（DTO 里的 @Pattern 管不了跨字段校验，放这里）
        if (!password.equals(request.getConfirmPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "两次输入的密码不一致");
        }

        // 2. 用户名不能重复。先查一次给出友好提示，真正的并发兜底靠 uk_username 唯一索引
        if (isUsernameRegistered(username)) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }

        // 3. 组装实体并落库
        User user = new User();
        user.setUsername(username);
        // 按需求明文存储。生产环境请改为 BCrypt 哈希，例如：
        // user.setPassword(passwordEncoder.encode(password));
        user.setPassword(password);
        // nickname 刻意留空（NULL）：新账号进游戏后由前端弹「请输入你想要的名称」引导首次设置，
        // 保证首页左上角显示的名称与登录账号天然不同。
        user.setStatus(1);
        user.setDeleted(0);
        // phone 不再采集，保持为空即可（数据库里该列已放开为可空）
        // diamonds / nickname_change_count 交给数据库默认值（0）
        // createTime / updateTime 交给数据库默认值填充，实体里留空即可

        boolean saved = save(user);
        if (!saved || user.getId() == null) {
            throw new BusinessException(ResultCode.SERVER_ERROR, "注册失败，请稍后重试");
        }

        log.info("用户注册成功: id={}, username={}", user.getId(), username);

        // 重新查一次，把数据库填充的 createTime 带回前端
        User persisted = getById(user.getId());
        return UserVO.from(persisted != null ? persisted : user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(LoginRequest request) {
        String account = request.getAccount().trim();
        String password = request.getPassword();

        // 先按用户名查。老数据（迁移前只有手机号/昵称）在迁移时把手机号回填进了 username，
        // 因此用手机号也还能登进来；再兜一层按昵称查，保证迁移前的使用习惯不被打断。
        User user = getOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, account), false);
        if (user == null) {
            user = getOne(Wrappers.<User>lambdaQuery().eq(User::getNickname, account), false);
        }

        // 账号不存在与密码错误返回同一个提示，避免被用来枚举用户名
        if (user == null || !password.equals(user.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        }

        // 记录最后登录时间。
        // 截断到秒，与数据库 DATETIME(0) 的精度保持一致，
        // 否则内存里的值带纳秒（09:43:28.2361126），直接回给前端会显得很突兀。
        LocalDateTime now = LocalDateTime.now().withNano(0);
        User update = new User();
        update.setId(user.getId());
        update.setLastLoginTime(now);
        updateById(update);
        user.setLastLoginTime(now);

        log.info("用户登录成功: id={}, account={}", user.getId(), account);

        // 占位 token，仅用于前端保存登录态；生产请换成 JWT 等方案
        String token = UUID.randomUUID().toString().replace("-", "");
        return new LoginVO(token, UserVO.from(user));
    }

    @Override
    public boolean isUsernameRegistered(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        Long count = getBaseMapper()
                .selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, username.trim()));
        return count != null && count > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO renameNickname(Long userId, String nickname) {
        String name = nickname == null ? "" : nickname.trim();

        // 1. 基础校验：非空、最多 7 个字（@Size 已挡一道，这里再兜底，因为 trim 可能改变长度）
        if (name.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "名称不能为空");
        }
        if (name.length() > NICKNAME_MAX_LEN) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "名称最长 7 个字");
        }

        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户不存在");
        }

        // 2. 名称没变化，直接返回，不扣钻石
        if (name.equals(user.getNickname())) {
            return UserVO.from(user);
        }

        boolean firstSet = user.getNickname() == null || user.getNickname().isBlank();
        if (firstSet) {
            // 3. 首次设置（新账号进游戏的「请输入你想要的名称」）：免费，只写名称
            update(Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, userId)
                    .set(User::getNickname, name));
            log.info("用户首次设置游戏名称: id={}, nickname={}", userId, name);
        } else {
            // 4. 改名：先做一次友好校验，给出明确的「钻石不足」提示
            if (user.getDiamonds() == null || user.getDiamonds() < RENAME_COST) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "钻石不足，改名需要 " + RENAME_COST + " 钻石");
            }
            // 乐观扣减：WHERE 带 diamonds >= 100，并发场景下余额不足的请求不会写进去
            boolean ok = update(Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, userId)
                    .ge(User::getDiamonds, RENAME_COST)
                    .set(User::getNickname, name)
                    .setSql("diamonds = diamonds - " + RENAME_COST)
                    .setSql("nickname_change_count = nickname_change_count + 1"));
            if (!ok) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "钻石不足，改名需要 " + RENAME_COST + " 钻石");
            }
            log.info("用户改名成功: id={}, nickname={}, 消耗钻石 {}", userId, name, RENAME_COST);
        }

        // 重新查一次，把扣减后的 diamonds / 计数带回前端
        User updated = getById(userId);
        return UserVO.from(updated != null ? updated : user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO addDiamonds(Long userId, long amount) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户不存在");
        }
        update(Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .setSql("diamonds = diamonds + " + amount));
        log.info("钻石充值（演示）: id={}, amount={}, 余额={}", userId, amount,
                (user.getDiamonds() == null ? 0 : user.getDiamonds()) + amount);
        User updated = getById(userId);
        return UserVO.from(updated != null ? updated : user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO changeDiamonds(Long userId, long amount, String reason) {
        if (amount == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "变更数量不能为 0");
        }
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户不存在");
        }

        if (amount > 0) {
            // 增加：直接累加
            update(Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, userId)
                    .setSql("diamonds = COALESCE(diamonds, 0) + " + amount));
        } else {
            // 扣减：需要扣 -amount 个，WHERE 带余额兜底，防止并发超支 / 扣成负数
            long cost = -amount;
            boolean ok = update(Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, userId)
                    .ge(User::getDiamonds, cost)
                    .setSql("diamonds = diamonds - " + cost));
            if (!ok) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "钻石不足，需要 " + cost + " 钻石");
            }
        }

        long before = user.getDiamonds() == null ? 0 : user.getDiamonds();
        log.info("钻石变更: id={}, amount={}, reason={}, 余额 {} -> {}",
                userId, amount, reason == null ? "-" : reason, before, before + amount);
        User updated = getById(userId);
        return UserVO.from(updated != null ? updated : user);
    }
}
