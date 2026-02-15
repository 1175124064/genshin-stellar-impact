package com.anime.battle.entity;

import lombok.Data;

/**
 * 玩家拥有的圣遗物实例（4 条随机副属性）
 */
@Data
public class ArtifactInstancePO {
    private Long id;
    private Long userId;
    private Long templateId;
    private String sub1Type;
    private Double sub1Value;
    private String sub2Type;
    private Double sub2Value;
    private String sub3Type;
    private Double sub3Value;
    private String sub4Type;
    private Double sub4Value;
}
