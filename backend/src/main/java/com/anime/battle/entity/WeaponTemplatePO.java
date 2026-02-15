package com.anime.battle.entity;

import lombok.Data;

/**
 * 武器模板：名称、品质、主属性固定；副属性在实例生成时随机
 */
@Data
public class WeaponTemplatePO {
    private Long id;
    private String code;
    private String name;
    /** 职业：弓箭/单手剑/大剑/法器/长柄武器，仅同职业角色可装备 */
    private String weaponType;
    private String rarity;
    private String mainStatType;
    private Double mainStatValue;
    private String iconPath;
}
