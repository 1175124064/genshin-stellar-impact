package com.anime.battle.entity;

import lombok.Data;

/**
 * 玩家资料：等级、摩拉、钻石
 */
@Data
public class PlayerProfilePO {
    private Long userId;
    private Integer level;
    private Integer currentExp;
    private Integer mora;
    private Integer diamonds;
    /** 积累经验：战斗获得后存入，可在角色栏分配给角色升级 */
    private Integer storedExp;
}
