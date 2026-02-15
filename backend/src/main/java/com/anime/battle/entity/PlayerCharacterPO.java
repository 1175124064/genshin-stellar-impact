package com.anime.battle.entity;

import lombok.Data;

/**
 * 玩家拥有角色（每个账号自己的角色，含等级、攻击等）
 */
@Data
public class PlayerCharacterPO {
    private Long id;
    private Long userId;
    /** 对应模板 ally_character.code，如 char-001 */
    private String characterCode;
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
    private String portraitUrl;
    private String skillIds;
    private Double critRate;
    private Double critDamage;
}
