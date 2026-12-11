package com.fenglin.springboottest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fenglin.springboottest.entity.User;

/**
 * 用户表 Mapper。
 *
 * <p>继承 {@link BaseMapper} 后即拥有基础的增删改查能力，注册/登录场景无需再手写 SQL。
 * 由启动类上的 {@code @MapperScan} 负责扫描注册。</p>
 */
public interface UserMapper extends BaseMapper<User> {
}
