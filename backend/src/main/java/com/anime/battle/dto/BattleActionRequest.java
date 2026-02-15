package com.anime.battle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 战斗行动请求：谁对谁使用什么技能
 */
@Data
public class BattleActionRequest {

    @NotBlank(message = "战斗会话 ID 不能为空")
    private String sessionId;

    /** 出手角色 ID（我方角色在 battle 中的 id） */
    @NotBlank(message = "出手角色不能为空")
    private String actorId;

    /** 使用的技能 ID */
    @NotBlank(message = "技能 ID 不能为空")
    private String skillId;

    /** 目标角色 ID（敌方，可为多目标时传多个，这里先单目标） */
    @NotNull(message = "目标不能为空")
    private String targetId;
}
