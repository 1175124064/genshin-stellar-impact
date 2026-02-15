package com.anime.battle.entity;

import lombok.Data;

/**
 * 角色当前装备：武器 + 圣遗物四部位
 */
@Data
public class CharacterEquipmentPO {
    private Long playerCharacterId;
    private Long weaponInstanceId;
    private Long artifactHeadId;
    private Long artifactHandsId;
    private Long artifactBodyId;
    private Long artifactFeetId;
}
