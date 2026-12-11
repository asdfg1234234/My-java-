-- ============================================================
--  应用启动时自动执行（由 spring.sql.init 驱动）
--  URL 中已带 createDatabaseIfNotExist=true，所以这里只需建表
--  整个脚本是幂等的：重复启动不会报错、不会丢数据
--
--  与 v1 的差异（注册方式由「手机号 + 短信验证码」改为「用户名 + 密码」）：
--    1. 新增 username 列 + 唯一索引 uk_username，作为新的登录账号
--    2. phone 从 NOT NULL 放开为可空（新注册不再采集手机号）
--    3. 老数据自动回填 username，保证升级后原账号仍能登录
--
--  与 v2 的差异（游戏内名称与登录账号解耦 + 钻石改名）：
--    4. nickname 收紧为 varchar(7)：最多 7 个字，NULL=未设置（新账号进游戏弹「请输入你想要的名称」）
--    5. 新增 diamonds（钻石余额，改名一次消耗 100）与 nickname_change_count（累计改名次数）
--    6. 历史数据修复：nickname 与 username 相同的一律清空，重新触发首次设置
-- ============================================================

-- ==================== 1. 新建库时建表（已存在则跳过） ====================
CREATE TABLE IF NOT EXISTS `t_user`
(
    `id`                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username`              VARCHAR(20)     NOT NULL COMMENT '用户名，同时作为登录账号',
    `phone`                 VARCHAR(11)              DEFAULT NULL COMMENT '手机号（可空，注册流程不采集，预留手机号绑定）',
    `password`              VARCHAR(64)     NOT NULL COMMENT '登录密码（按需求明文存储，生产环境请改为 BCrypt 哈希）',
    `nickname`              VARCHAR(7)               DEFAULT NULL COMMENT '游戏内显示名称（首页左上角）；NULL=未设置，新账号登录后提示输入；最多7个字',
    `diamonds`              BIGINT          NOT NULL DEFAULT 0 COMMENT '钻石余额（改名一次消耗100）',
    `nickname_change_count` INT             NOT NULL DEFAULT 0 COMMENT '累计改名次数（不含首次设置）',
    `sms_code`              VARCHAR(10)              DEFAULT NULL COMMENT '历史字段：短信验证码留痕（当前注册流程已不使用）',
    `status`                TINYINT         NOT NULL DEFAULT 1 COMMENT '账号状态：1-正常，0-禁用',
    `last_login_time`       DATETIME                 DEFAULT NULL COMMENT '最后登录时间',
    `create_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册（创建）时间',
    `update_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`               TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`) COMMENT '用户名唯一索引，从数据库层面兜底防重复注册',
    UNIQUE KEY `uk_phone` (`phone`) COMMENT '手机号唯一索引（可空列，多行 NULL 互不冲突）'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '用户表';

-- ==================== 2. v1 -> v2 老库迁移（对已存在的 t_user 生效，全部幂等） ====================
-- MySQL 8 不支持 ALTER TABLE ... ADD COLUMN IF NOT EXISTS，
-- 这里用 information_schema 判断 + 动态 SQL（PREPARE/EXECUTE）实现「缺什么补什么」，
-- 不依赖存储过程，因此能直接被 Spring 的脚本执行器按分号拆开逐条执行。

-- 2.1 补 username 列（已存在时执行 SELECT 1 空跑）
SET @has_username := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_user' AND COLUMN_NAME = 'username');
SET @ddl_username := IF(@has_username = 0, 'ALTER TABLE `t_user` ADD COLUMN `username` VARCHAR(20) NULL AFTER `id`', 'SELECT 1');
PREPARE stmt_username FROM @ddl_username;
EXECUTE stmt_username;
DEALLOCATE PREPARE stmt_username;

-- 2.2 phone 放开为可空（本身就是可空时，这句重复执行也不会报错）
ALTER TABLE `t_user` MODIFY COLUMN `phone` VARCHAR(11) NULL COMMENT '手机号（可空，注册流程不采集，预留手机号绑定）';

-- 2.3 老数据回填用户名：优先沿用原手机号（原本就有唯一索引，保证不重复），
--     再退化为 user + 主键 ID。两条 UPDATE 只作用于 username 仍为空的行，可反复执行。
UPDATE `t_user` SET `username` = `phone` WHERE `username` IS NULL AND `phone` IS NOT NULL;
UPDATE `t_user` SET `username` = CONCAT('user', `id`) WHERE `username` IS NULL;

-- 2.4 补用户名唯一索引（已存在时空跑）
SET @has_uk_username := (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_user' AND INDEX_NAME = 'uk_username');
SET @ddl_uk := IF(@has_uk_username = 0, 'ALTER TABLE `t_user` ADD UNIQUE KEY `uk_username` (`username`)', 'SELECT 1');
PREPARE stmt_uk FROM @ddl_uk;
EXECUTE stmt_uk;
DEALLOCATE PREPARE stmt_uk;

-- 2.5 把 username 收紧为 NOT NULL（只有在确认没有空值时才执行，避免迁移中断）
-- 注意：动态 SQL 字符串里刻意不写 COMMENT，避免单引号转义给脚本拆分带来额外风险
SET @null_username := (SELECT COUNT(*) FROM `t_user` WHERE `username` IS NULL);
SET @ddl_not_null := IF(@null_username = 0, 'ALTER TABLE `t_user` MODIFY COLUMN `username` VARCHAR(20) NOT NULL', 'SELECT 1');
PREPARE stmt_not_null FROM @ddl_not_null;
EXECUTE stmt_not_null;
DEALLOCATE PREPARE stmt_not_null;

-- ==================== 3. v2 -> v3 迁移（名称解耦 + 钻石改名，全部幂等） ====================

-- 3.1 历史数据修复：与登录账号相同的昵称、空串、超长昵称一律清空，
--     清空后前端检测 nickname 为 NULL，重新弹出「请输入你想要的名称」（首次设置免费）
UPDATE `t_user` SET `nickname` = NULL
 WHERE `nickname` = `username`
    OR TRIM(`nickname`) = ''
    OR CHAR_LENGTH(`nickname`) > 7;

-- 3.2 nickname 收紧为 varchar(7)（utf8mb4 下即最多 7 个字符/汉字；本身已是该定义时重复执行无害）
ALTER TABLE `t_user` MODIFY COLUMN `nickname` VARCHAR(7) NULL COMMENT '游戏内显示名称（首页左上角）；NULL=未设置，新账号登录后提示输入；最多7个字';

-- 3.3 补 diamonds 列（已存在时空跑；动态 SQL 里不写 COMMENT，避免单引号转义问题）
SET @has_diamonds := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_user' AND COLUMN_NAME = 'diamonds');
SET @ddl_diamonds := IF(@has_diamonds = 0, 'ALTER TABLE `t_user` ADD COLUMN `diamonds` BIGINT NOT NULL DEFAULT 0 AFTER `nickname`', 'SELECT 1');
PREPARE stmt_diamonds FROM @ddl_diamonds;
EXECUTE stmt_diamonds;
DEALLOCATE PREPARE stmt_diamonds;

-- 3.4 补 nickname_change_count 列（已存在时空跑）
SET @has_ncc := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_user' AND COLUMN_NAME = 'nickname_change_count');
SET @ddl_ncc := IF(@has_ncc = 0, 'ALTER TABLE `t_user` ADD COLUMN `nickname_change_count` INT NOT NULL DEFAULT 0 AFTER `diamonds`', 'SELECT 1');
PREPARE stmt_ncc FROM @ddl_ncc;
EXECUTE stmt_ncc;
DEALLOCATE PREPARE stmt_ncc;

-- ==================== 4. v3 -> v4 游戏存档跨设备同步（幂等） ====================
-- 一张表存整个游戏存档 JSON（金币/签到/任务/背包/好友/公会/订单等），
-- 钻石余额仍以 t_user.diamonds 为准（见 change-diamonds 接口），存档里也带一份仅作展示。
CREATE TABLE IF NOT EXISTS `t_game_state`
(
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID（对应 t_user.id）',
    `state_json`  LONGTEXT        NOT NULL COMMENT '游戏存档JSON（整包）',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '游戏存档表（跨设备同步）';
