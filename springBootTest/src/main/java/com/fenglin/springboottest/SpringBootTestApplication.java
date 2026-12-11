package com.fenglin.springboottest;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 应用启动入口。
 *
 * <p>说明：改造前 {@code src/main/java} 目录为空，工程里只剩 {@code target/} 下的编译产物，
 * 本文件按原类名（{@code SpringBootTestApplication}）还原，并新增 {@link MapperScan}
 * 用于扫描 MyBatis-Plus 的 Mapper 接口。</p>
 */
@SpringBootApplication
@MapperScan("com.fenglin.springboottest.mapper")
public class SpringBootTestApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringBootTestApplication.class, args);
    }

}
