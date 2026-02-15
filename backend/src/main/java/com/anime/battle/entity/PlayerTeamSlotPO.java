package com.anime.battle.entity;

import lombok.Data;

/**
 * 玩家配队槽位（1-4 位）
 */
@Data
public class PlayerTeamSlotPO {
    private Long userId;
    private Integer slotIndex;
    private Long playerCharacterId;
}
