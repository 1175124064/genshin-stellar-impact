package com.anime.battle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 装备提供的属性加成汇总（穿戴时加在角色基础属性上，脱下时恢复基础值）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentBonuses {
    private int attack;
    private int defense;
    private int speed;
    private int hp;
    /** 暴击率加成（小数，如 0.10 表示 +10%） */
    private double critRate;
    /** 暴击伤害加成（小数，如 0.50 表示 +50%） */
    private double critDamage;
}
