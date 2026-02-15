package com.anime.battle.entity;

import lombok.Data;

/**
 * 怪物表持久化对象
 */
@Data
public class MonsterPO {
    private Long id;
    /** 业务编号，如 enemy-001 */
    private String code;
    private String name;
    private String element;
    /** 职业：弓箭/单手剑/大剑/法器/长柄武器（怪物可空） */
    private String weaponType;
    private Integer maxHp;
    private Integer attack;
    private Integer defense;
    private Integer speed;
    private Integer maxEnergy;
    private String portraitUrl;
    private String skillIds;
    private String passiveIds;
    private Double critRate;
    private Double critDamage;
    private Integer expOnDeath;
}
