package com.anime.battle.entity;

import lombok.Data;

/**
 * 圣遗物模板：部位 head/hands/body/feet，主属性固定，副属性随机
 */
@Data
public class ArtifactTemplatePO {
    private Long id;
    private String code;
    private String name;
    private String rarity;
    private String slot;
    private String mainStatType;
    private Double mainStatValue;
    private String iconPath;
}
