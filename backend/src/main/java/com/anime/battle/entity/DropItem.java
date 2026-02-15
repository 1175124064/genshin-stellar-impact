package com.anime.battle.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 掉落物（怪物死亡时掉落）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DropItem {

    private String id;
    private String name;
    private int quantity;
}
