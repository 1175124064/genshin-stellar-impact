package com.anime.battle.entity;

import lombok.Data;

/**
 * 用户表持久化对象
 */
@Data
public class UserPO {
    private Long id;
    private String username;
    private String password;
    private java.time.LocalDateTime createdAt;
}
