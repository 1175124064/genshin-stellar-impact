package com.anime.battle.entity;

import lombok.Data;

/**
 * 角色表（我方）持久化对象
 */
@Data
public class AllyCharacterPO {
    private Long id;
    /** 业务编号，如 char-001 */
    private String code;
    private String name;
    private String element;
    /** 职业：弓箭/单手剑/大剑/法器/长柄武器 */
    private String weaponType;
    private Integer level;
    private Integer currentExp;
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
}
