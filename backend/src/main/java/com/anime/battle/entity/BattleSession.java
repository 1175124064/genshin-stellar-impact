package com.anime.battle.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 一场战斗会话（回合制）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BattleSession {

    private String sessionId;
    /** 我方角色（当前战斗中的快照） */
    @Builder.Default
    private List<Character> allies = new ArrayList<>();
    /** 敌方角色 */
    @Builder.Default
    private List<Character> enemies = new ArrayList<>();
    /** 当前回合数 */
    private int currentRound;
    /** 当前行动的角色索引（按速度排序后的顺序） */
    private int currentActorIndex;
    /** 本回合行动顺序（角色在战斗中的临时 ID） */
    private List<String> turnOrder;
    /** 状态：进行中 / 胜利 / 失败 */
    private BattleStatus status;
    /** 战斗日志（最近 N 条） */
    @Builder.Default
    private List<String> battleLog = new ArrayList<>();
    /** 上一次受击的目标角色 ID（用于前端受击动画，敌我均可） */
    private String lastHitTargetId;
    /** 上一次造成的伤害数值（用于前端飘字；多段时为总伤害） */
    private Integer lastDamageAmount;
    /** 多段伤害时每段数值（用于前端多段飘字）；单段时为空 */
    private List<Integer> lastDamageHits;
    /** 上一次是否暴击（多段时表示是否有任一段暴击） */
    private Boolean lastWasCrit;
    /** 战斗胜利时的掉落物汇总（仅 VICTORY 时有值） */
    @Builder.Default
    private List<DropItem> battleDrops = new ArrayList<>();
    /** 创建本场战斗的玩家 ID（用于结算经验） */
    private Long userId;
    /** 战斗胜利时获得的经验（仅 VICTORY 时有值，来自被击败怪物的 exp_on_death 之和） */
    private Integer battleExp;

    public enum BattleStatus {
        IN_PROGRESS,
        VICTORY,
        DEFEAT
    }
}
