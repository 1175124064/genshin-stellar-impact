package com.anime.battle.entity;

import lombok.Data;

/**
 * 玩家背包：user_id + item_id + quantity
 */
@Data
public class PlayerInventoryPO {
    private Long userId;
    private String itemId;
    private Integer quantity;
}
