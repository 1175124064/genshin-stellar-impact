package com.anime.battle.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 动漫角色（战斗单位）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Character {

    private String id;
    private String name;
    /** 元素/属性：火、冰、雷、风、物理等 */
    private String element;
    /** 生命上限 */
    private int maxHp;
    /** 当前生命 */
    private int currentHp;
    /** 攻击力（战斗内可能被被动等加成） */
    private int attack;
    /** 防御力（战斗内可能被被动等加成） */
    private int defense;
    /** 进入战斗时的基础攻击（被动生效前），用于前端展示运算过程 */
    private Integer baseAttack;
    /** 进入战斗时的基础防御（被动生效前），用于前端展示运算过程 */
    private Integer baseDefense;
    /** 速度（决定行动条顺序） */
    private int speed;
    /** 立绘图片 URL（可选，前端未设置时使用 /portraits/{id}.png） */
    private String portraitUrl;
    /** 技能 ID 列表（普攻、战技、终结技） */
    private List<String> skillIds;
    /** 被动技能 ID 列表（进入战斗时生效，整场持续） */
    private List<String> passiveIds;
    /** 掉落物（仅敌方有，死亡时掉落） */
    private List<DropItem> drops;
    /** 暴击率（0～1，默认 0.3 即 30%） */
    private Double critRate;
    /** 暴击伤害加成（0.5 表示 50%，暴击时伤害为 1.5 倍） */
    private Double critDamage;
    /** 角色等级（我方角色从 DB 带出） */
    private Integer level;
    /** 当前等级内经验（我方角色从 DB 带出） */
    private Integer currentExp;
    /** 升到下一级所需经验（我方角色，由等级表算出） */
    private Integer expToNext;
    /** 死亡时给予的经验（仅敌方有） */
    private Integer expOnDeath;
    /** 能量条上限（终结技需满能量） */
    private Integer maxEnergy;
    /** 当前能量（战斗内独立，普攻+10、战技+20、受击按伤害比例+5或+15，终结技消耗全部） */
    private Integer currentEnergy;

    public boolean isAlive() {
        return currentHp > 0;
    }
}
