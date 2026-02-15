package com.anime.battle.entity;

import lombok.Data;

/**
 * 怪物掉落表持久化对象
 */
@Data
public class MonsterDropPO {
    private Long monsterId;
    private String itemId;
    private String itemName;
    private Integer quantity;
}
