package com.anime.battle.entity;

import lombok.Data;

/**
 * 物品主数据
 */
@Data
public class ItemPO {
    private String id;
    private String name;
    private String description;
    private String attribute;
    private String iconPath;
    /** 品质：普通、优秀、精良、稀有、传奇 */
    private String quality;
}
