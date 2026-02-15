package com.anime.battle.entity;

import lombok.Data;

/** 开局发放物品配置（从 starter_item 表读取） */
@Data
public class StarterItemPO {
    private String itemId;
    private Integer quantity;
}
