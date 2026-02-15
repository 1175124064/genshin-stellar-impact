package com.anime.battle.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 技能
 * 类型：普攻 / 战技 / 终结技 / 被动（被动进入战斗时生效，整场持续）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Skill {

    private String id;
    private String name;
    /** 类型：BASIC / SKILL / ULTIMATE / PASSIVE */
    private SkillType type;
    /** 技能描述（被动等说明） */
    private String description;
    /** 倍率或固定伤害（可后续扩展为公式）；被动时可为 0 */
    private double damageMultiplier;
    /** 是否群攻 */
    private boolean aoe;
    /** 效果类型（被动：BUFF_ATK_PCT/BUFF_DEF_PCT；终结技：FORCE_CRIT 等） */
    private EffectType effectType;
    /** 效果数值（如 BUFF_ATK_PCT 的 100 表示 +100%） */
    private Double effectValue;
    /** 多段攻击：最小段数（含），与 hitCountMax 同时非空时按多段计算 */
    private Integer hitCountMin;
    /** 多段攻击：最大段数（含），随机取 [hitCountMin, hitCountMax] */
    private Integer hitCountMax;
    /** 多段攻击：每段伤害倍率（如 0.3 表示每段 30% 攻击力） */
    private Double multiplierPerHit;

    public enum SkillType {
        BASIC,    // 普攻
        SKILL,    // 战技
        ULTIMATE, // 终结技
        PASSIVE   // 被动
    }

    public enum EffectType {
        NONE,
        BUFF_ATK_PCT,   // 编队进入战斗时攻击力提升 x%
        BUFF_DEF_PCT,   // 编队进入战斗时防御力提升 x%
        FORCE_CRIT,     // 必定暴击
        START_ENERGY    // 开局额外回复 x 点能量（仅对拥有该被动的角色生效）
    }
}
