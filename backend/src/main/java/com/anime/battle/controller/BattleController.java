package com.anime.battle.controller;

import com.anime.battle.dto.BattleActionRequest;
import com.anime.battle.entity.BattleSession;
import com.anime.battle.entity.Character;
import com.anime.battle.entity.Skill;
import com.anime.battle.service.BattleService;
import com.anime.battle.service.CharacterDataService;
import com.anime.battle.service.SkillDataService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 战斗与基础数据 API
 */
@RestController
@RequestMapping("/api")
public class BattleController {

    private final BattleService battleService;
    private final CharacterDataService characterDataService;
    private final SkillDataService skillDataService;

    public BattleController(BattleService battleService,
                            CharacterDataService characterDataService,
                            SkillDataService skillDataService) {
        this.battleService = battleService;
        this.characterDataService = characterDataService;
        this.skillDataService = skillDataService;
    }

    /** 获取所有可选角色 */
    @GetMapping("/characters")
    public List<Character> listCharacters() {
        return characterDataService.listAll();
    }

    /** 获取所有技能 */
    @GetMapping("/skills")
    public List<Skill> listSkills() {
        return skillDataService.listAll();
    }

    /** 创建战斗：allyIds 为玩家角色 id 数组（数字）或模板 code（字符串），enemyIds 为怪物 code 数组，需已登录以结算经验 */
    @PostMapping("/battle/create")
    public ResponseEntity<BattleSession> createBattle(@RequestBody Map<String, Object> body,
                                                      jakarta.servlet.http.HttpSession httpSession) {
        Object allyIdsObj = body.getOrDefault("allyIds", List.of());
        List<?> allyIds = allyIdsObj instanceof List ? (List<?>) allyIdsObj : List.of();
        Object enemyIdsObj = body.get("enemyIds");
        @SuppressWarnings("unchecked")
        List<String> enemyIds = enemyIdsObj instanceof List ? (List<String>) enemyIdsObj : List.of();
        Long userId = (Long) httpSession.getAttribute("userId");
        BattleSession session = battleService.createBattle(allyIds, enemyIds, userId);
        return ResponseEntity.ok(session);
    }

    /** 查询战斗状态 */
    @GetMapping("/battle/{sessionId}")
    public ResponseEntity<BattleSession> getBattle(@PathVariable String sessionId) {
        return ResponseEntity.ok(battleService.getSession(sessionId));
    }

    /** 执行一次战斗行动 */
    @PostMapping("/battle/action")
    public ResponseEntity<BattleSession> executeAction(@Valid @RequestBody BattleActionRequest request) {
        BattleSession session = battleService.executeAction(request);
        return ResponseEntity.ok(session);
    }

    /** 若当前是敌方回合则自动执行直到轮到我方或战斗结束（防止前端卡在“敌方回合”） */
    @PostMapping("/run-enemy-turn")                                                                                                                                                                 
    public ResponseEntity<BattleSession> runEnemyTurn(@RequestBody Map<String, String> body) {
        String sessionId = body.get("sessionId");
        if (sessionId == null || sessionId.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        BattleSession session = battleService.runEnemyTurnsIfNeeded(sessionId);
        return ResponseEntity.ok(session);
    }
}
