-- ============================================================
--  幻境启元 - 用户注册登录模块  数据库初始化脚本（手动执行版）
--  目标数据库：MySQL 8.0
--  说明：本脚本可重复执行（幂等），不会破坏已有数据
--
--  与 v1 的差异（注册方式由「手机号 + 短信验证码」改为「用户名 + 密码」）：
--    1. 新增 username 列 + 唯一索引 uk_username，作为新的登录账号
--    2. phone 从 NOT NULL 放开为可空（新注册不再采集手机号）
--    3. 老数据自动回填 username，保证升级后原账号仍能登录
--
--  提示：后端启动时也会自动执行 classpath:db/schema.sql（内容与此处一致），
--        所以正常情况下并不需要手动执行本文件。
-- ============================================================

-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS `game_auth`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE `game_auth`;

-- 2. 创建用户表（已存在则跳过）
CREATE TABLE IF NOT EXISTS `t_user`
(
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username`        VARCHAR(20)     NOT NULL COMMENT '用户名，同时作为登录账号',
    `phone`           VARCHAR(11)              DEFAULT NULL COMMENT '手机号（可空，注册流程不采集，预留手机号绑定）',
    `password`        VARCHAR(64)     NOT NULL COMMENT '登录密码（按需求明文存储，生产环境请改为 BCrypt 哈希）',
    `nickname`        VARCHAR(50)              DEFAULT NULL COMMENT '昵称',
    `sms_code`        VARCHAR(10)              DEFAULT NULL COMMENT '历史字段：短信验证码留痕（当前注册流程已不使用）',
    `status`          TINYINT         NOT NULL DEFAULT 1 COMMENT '账号状态：1-正常，0-禁用',
    `last_login_time` DATETIME                 DEFAULT NULL COMMENT '最后登录时间',
    `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册（创建）时间',
    `update_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`) COMMENT '用户名唯一索引，从数据库层面兜底防重复注册',
    UNIQUE KEY `uk_phone` (`phone`) COMMENT '手机号唯一索引（可空列，多行 NULL 互不冲突）'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '用户表';

-- 3. 老库迁移（对已存在的 t_user 生效，全部幂等）
-- MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，用 information_schema 判断 + 动态 SQL 实现

-- 3.1 补 username 列
SET @has_username := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_user' AND COLUMN_NAME = 'username');
SET @ddl_username := IF(@has_username = 0, 'ALTER TABLE `t_user` ADD COLUMN `username` VARCHAR(20) NULL AFTER `id`', 'SELECT 1');
PREPARE stmt_username FROM @ddl_username;
EXECUTE stmt_username;
DEALLOCATE PREPARE stmt_username;

-- 3.2 phone 放开为可空
ALTER TABLE `t_user` MODIFY COLUMN `phone` VARCHAR(11) NULL COMMENT '手机号（可空，注册流程不采集，预留手机号绑定）';

-- 3.3 老数据回填用户名：优先沿用原手机号，再退化为 user + 主键 ID
UPDATE `t_user` SET `username` = `phone` WHERE `username` IS NULL AND `phone` IS NOT NULL;
UPDATE `t_user` SET `username` = CONCAT('user', `id`) WHERE `username` IS NULL;

-- 3.4 补用户名唯一索引
SET @has_uk_username := (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_user' AND INDEX_NAME = 'uk_username');
SET @ddl_uk := IF(@has_uk_username = 0, 'ALTER TABLE `t_user` ADD UNIQUE KEY `uk_username` (`username`)', 'SELECT 1');
PREPARE stmt_uk FROM @ddl_uk;
EXECUTE stmt_uk;
DEALLOCATE PREPARE stmt_uk;

-- 3.5 username 收紧为 NOT NULL（只有在没有空值时才执行）
SET @null_username := (SELECT COUNT(*) FROM `t_user` WHERE `username` IS NULL);
SET @ddl_not_null := IF(@null_username = 0, 'ALTER TABLE `t_user` MODIFY COLUMN `username` VARCHAR(20) NOT NULL', 'SELECT 1');
PREPARE stmt_not_null FROM @ddl_not_null;
EXECUTE stmt_not_null;
DEALLOCATE PREPARE stmt_not_null;

-- 4. v3 -> v4：游戏存档表（跨设备同步，幂等）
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

-- 5. 验证结果
SELECT '数据库与表结构升级完成' AS msg;
SHOW TABLES FROM `game_auth`;
