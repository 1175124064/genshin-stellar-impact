package com.anime.battle;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 动漫人物战斗系统 - 后端启动类
 */
@SpringBootApplication
@MapperScan("com.anime.battle.mapper")
public class AnimeBattleApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnimeBattleApplication.class, args);
    }
}
