package com.anime.battle.service;

import com.anime.battle.dto.BattleActionRequest;
import com.anime.battle.dto.EquipmentBonuses;
import com.anime.battle.entity.BattleSession;
import com.anime.battle.entity.Character;
import com.anime.battle.entity.DropItem;
import com.anime.battle.entity.Skill;
import com.anime.battle.entity.Skill.EffectType;
import com.anime.battle.entity.Skill.SkillType;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

/**
 * 回合制战斗核心服务（内存版，暂不持久化）
 * 能量上限以角色/怪物数据为准（DB max_energy），仅当未配置时使用下方默认值。
 */
@Service
public class BattleService {

    /** 仅当角色未配置 maxEnergy 时使用；正常应从 DB/模板读取，不同角色可不同（如 60、100） */
    private static final int FALLBACK_MAX_ENERGY = 100;

    private final Map<String, BattleSession> sessions = new ConcurrentHashMap<>();
    private final CharacterDataService characterData;
    private final SkillDataService skillData;
    private final PlayerProfileService playerProfileService;
    private final PlayerCharacterService playerCharacterService;
    private final InventoryService inventoryService;
    private final EquipmentService equipmentService;

    public BattleService(CharacterDataService characterData, SkillDataService skillData,
                         PlayerProfileService playerProfileService,
                         PlayerCharacterService playerCharacterService,
                         InventoryService inventoryService,
                         EquipmentService equipmentService) {
        this.characterData = characterData;
        this.skillData = skillData;
        this.playerProfileService = playerProfileService;
        this.playerCharacterService = playerCharacterService;
        this.inventoryService = inventoryService;
        this.equipmentService = equipmentService;
    }

    /**
     * 创建新战斗：allyIds 为玩家角色 id 列表（Number）或模板 code 列表（String），enemyIds 为怪物 code 列表
     */
    public BattleSession createBattle(List<?> allyIds, List<String> enemyIds, Long userId) {
        List<Character> allies = new ArrayList<>();
        for (Object id : allyIds != null ? allyIds : List.of()) {
            Character c = null;
            Long pcId = null;
            if (id instanceof Number) {
                pcId = ((Number) id).longValue();
                var po = userId != null ? playerCharacterService.getByIdAndUserId(pcId, userId) : null;
                c = po != null ? characterData.characterFromPlayerCharacter(po) : null;
            } else if (id != null) {
                c = characterData.getById(id.toString());
            }
            if (c != null) {
                if (pcId != null) {
                    EquipmentBonuses bonus = equipmentService.getEquipmentBonuses(pcId);
                    c.setAttack(c.getAttack() + bonus.getAttack());
                    c.setDefense(c.getDefense() + bonus.getDefense());
                    c.setSpeed(c.getSpeed() + bonus.getSpeed());
                    int newMaxHp = c.getMaxHp() + bonus.getHp();
                    c.setMaxHp(newMaxHp);
                    c.setCurrentHp(newMaxHp);
                    c.setCritRate((c.getCritRate() != null ? c.getCritRate() : 0.3) + bonus.getCritRate());
                    c.setCritDamage((c.getCritDamage() != null ? c.getCritDamage() : 0.5) + bonus.getCritDamage());
                }
                allies.add(copyCharacter(c));
            }
        }
        List<Character> enemies = new ArrayList<>();
        for (int i = 0; i < enemyIds.size(); i++) {
            Character template = characterData.getById(enemyIds.get(i));
            if (template != null) {
                Character copy = copyCharacter(template);
                copy.setId(copy.getId() + "-" + i);
                enemies.add(copy);
            }
        }

        if (allies.isEmpty() || enemies.isEmpty()) {
            throw new IllegalArgumentException("我方或敌方角色列表不能为空");
        }

        applyPassives(allies);

        List<Character> allUnits = new ArrayList<>();
        allUnits.addAll(allies);
        allUnits.addAll(enemies);
        List<String> turnOrder = computeTurnOrder(allUnits);

        BattleSession session = BattleSession.builder()
                .sessionId(UUID.randomUUID().toString())
                .userId(userId)
                .allies(new ArrayList<>(allies))
                .enemies(new ArrayList<>(enemies))
                .currentRound(1)
                .currentActorIndex(0)
                .turnOrder(turnOrder)
                .status(BattleSession.BattleStatus.IN_PROGRESS)
                .battleLog(new ArrayList<>(List.of("战斗开始！")))
                .build();

        sessions.put(session.getSessionId(), session);
        return session;
    }

    /**
     * 获取战斗状态
     */
    public BattleSession getSession(String sessionId) {
        BattleSession session = sessions.get(sessionId);
        if (session == null) {
            throw new NoSuchElementException("战斗不存在: " + sessionId);
        }
        return session;
    }

    /**
     * 执行一次行动：普攻/战技/终结技。
     * 若行动后轮到敌方，则自动执行敌方回合，直到轮到我方或战斗结束（回合制）。
     */
    public BattleSession executeAction(BattleActionRequest request) {
        BattleSession session = getSession(request.getSessionId());
        if (session.getStatus() != BattleSession.BattleStatus.IN_PROGRESS) {
            throw new IllegalStateException("战斗已结束，无法继续操作");
        }

        Character actor = findCharacter(session, request.getActorId());
        Character target = findCharacter(session, request.getTargetId());
        Skill skill = skillData.getById(request.getSkillId());
        if (actor == null || target == null || skill == null) {
            throw new IllegalArgumentException("角色或技能不存在");
        }
        if (!actor.isAlive() || !target.isAlive()) {
            throw new IllegalStateException("角色已阵亡");
        }
        String effectiveSkillId = request.getSkillId();
        if (skill.getType() == SkillType.ULTIMATE) {
            int maxE = actor.getMaxEnergy() != null ? actor.getMaxEnergy() : FALLBACK_MAX_ENERGY;
            int curE = actor.getCurrentEnergy() != null ? actor.getCurrentEnergy() : 0;
            if (curE < maxE) {
                // 能量不足时自动降级为普攻/战技，避免自动战斗卡住
                effectiveSkillId = fallbackNonUltimateSkill(actor);
            }
        }

        applyOneAction(session, request.getActorId(), effectiveSkillId, request.getTargetId());

        // 敌方回合由前端延迟后请求 runEnemyTurnsIfNeeded，方便玩家看清“敌方回合”再看到怪物攻击
        return session;
    }

    /** 能量不足无法放终结技时，返回该角色第一个非终结技技能（普攻/战技） */
    private String fallbackNonUltimateSkill(Character actor) {
        List<String> ids = actor.getSkillIds();
        if (ids == null || ids.isEmpty()) return "skill-basic";
        for (String sid : ids) {
            Skill s = skillData.getById(sid);
            if (s != null && s.getType() != SkillType.ULTIMATE) return sid;
        }
        return ids.get(0);
    }

    /**
     * 执行单次行动（不校验回合），并推进回合、检查战斗结束
     */
    private void applyOneAction(BattleSession session, String actorId, String skillId, String targetId) {
        Character actor = findCharacter(session, actorId);
        Character target = findCharacter(session, targetId);
        Skill skill = skillData.getById(skillId);
        if (actor == null || target == null || skill == null) return;
        if (!actor.isAlive() || !target.isAlive()) return;

        double critRate = actor.getCritRate() != null ? actor.getCritRate() : 0.3;
        double critDamage = actor.getCritDamage() != null ? actor.getCritDamage() : 0.5;
        boolean forceCrit = skill.getEffectType() != null && skill.getEffectType() == EffectType.FORCE_CRIT;

        if (skill.getHitCountMin() != null && skill.getHitCountMax() != null && skill.getMultiplierPerHit() != null) {
            // 多段攻击：随机段数 [hitCountMin, hitCountMax]，每段独立计算伤害与暴击
            int minH = Math.max(1, skill.getHitCountMin());
            int maxH = Math.max(minH, skill.getHitCountMax());
            int hitCount = minH + RandomGenerator.getDefault().nextInt(maxH - minH + 1);
            List<Integer> hitDamages = new ArrayList<>(hitCount);
            int totalDamage = 0;
            boolean anyCrit = false;
            for (int i = 0; i < hitCount; i++) {
                int baseD = calculateDamageWithMultiplier(actor, target, skill.getMultiplierPerHit());
                boolean isCrit = forceCrit || RandomGenerator.getDefault().nextDouble() < critRate;
                if (isCrit) {
                    baseD = Math.max(1, (int) (baseD * (1 + critDamage)));
                    anyCrit = true;
                }
                hitDamages.add(baseD);
                totalDamage += baseD;
            }
            int newHp = Math.max(0, target.getCurrentHp() - totalDamage);
            target.setCurrentHp(newHp);

            applyTargetEnergyFromDamage(session, target, totalDamage);
            applyActorEnergyAfterSkill(actor, skill);
            String log = String.format("%s 对 %s 使用了 %s，造成 %d 段伤害共 %d 点。%s",
                    actor.getName(), target.getName(), skill.getName(), hitCount, totalDamage,
                    anyCrit ? "（含暴击）" : "");
            session.getBattleLog().add(log);
            session.setLastHitTargetId(targetId);
            session.setLastDamageAmount(totalDamage);
            session.setLastDamageHits(hitDamages);
            session.setLastWasCrit(anyCrit);
        } else {
            // 单段
            int damage = calculateDamage(actor, target, skill);
            boolean isCrit = forceCrit || RandomGenerator.getDefault().nextDouble() < critRate;
            if (isCrit) {
                damage = Math.max(1, (int) (damage * (1 + critDamage)));
            }
            int newHp = Math.max(0, target.getCurrentHp() - damage);
            target.setCurrentHp(newHp);

            applyTargetEnergyFromDamage(session, target, damage);
            applyActorEnergyAfterSkill(actor, skill);
            String log = isCrit
                    ? String.format("%s 对 %s 使用了 %s，打出了暴击！造成 %d 点伤害。", actor.getName(), target.getName(), skill.getName(), damage)
                    : String.format("%s 对 %s 使用了 %s，造成 %d 点伤害。", actor.getName(), target.getName(), skill.getName(), damage);
            session.getBattleLog().add(log);
            session.setLastHitTargetId(targetId);
            session.setLastDamageAmount(damage);
            session.setLastDamageHits(null);
            session.setLastWasCrit(isCrit);
        }

        advanceTurn(session);
        checkBattleEnd(session);
    }

    private void applyTargetEnergyFromDamage(BattleSession session, Character target, int damage) {
        int targetMaxHp = target.getMaxHp();
        int targetEnergy = target.getCurrentEnergy() != null ? target.getCurrentEnergy() : 0;
        int targetMaxEnergy = target.getMaxEnergy() != null ? target.getMaxEnergy() : FALLBACK_MAX_ENERGY;
        if (target.isAlive() && targetMaxEnergy > 0) {
            int add = (targetMaxHp > 0 && damage < targetMaxHp * 0.25) ? 5 : 15;
            target.setCurrentEnergy(Math.min(targetMaxEnergy, targetEnergy + add));
        }
    }

    private void applyActorEnergyAfterSkill(Character actor, Skill skill) {
        int actorMaxE = actor.getMaxEnergy() != null ? actor.getMaxEnergy() : FALLBACK_MAX_ENERGY;
        int actorCurE = actor.getCurrentEnergy() != null ? actor.getCurrentEnergy() : 0;
        if (skill.getType() == SkillType.ULTIMATE) {
            actor.setCurrentEnergy(0);
        } else if (skill.getType() == SkillType.BASIC) {
            actor.setCurrentEnergy(Math.min(actorMaxE, actorCurE + 10));
        } else if (skill.getType() == SkillType.SKILL) {
            actor.setCurrentEnergy(Math.min(actorMaxE, actorCurE + 20));
        }
    }

    /**
     * 由 API 调用：若当前是敌方回合则只执行「一个」敌方行动并返回，方便前端每次展示一次受击特效
     */
    public BattleSession runEnemyTurnsIfNeeded(String sessionId) {
        BattleSession session = getSession(sessionId);
        if (session.getStatus() != BattleSession.BattleStatus.IN_PROGRESS) return session;
        runOneEnemyTurn(session);
        return session;
    }

    /**
     * 执行一次敌方行动（若当前行动者是敌方且存活），执行后即返回，由前端多次请求实现多怪依次攻击与特效
     */
    private void runOneEnemyTurn(BattleSession session) {
        if (session.getStatus() != BattleSession.BattleStatus.IN_PROGRESS) return;
        RandomGenerator rng = RandomGenerator.getDefault();
        int idx = session.getCurrentActorIndex();
        List<String> order = session.getTurnOrder();
        if (idx < 0 || idx >= order.size()) return;

        String currentId = order.get(idx);
        Character current = findCharacter(session, currentId);
        if (current == null || !current.isAlive()) {
            advanceTurn(session);
            return;
        }

        boolean isEnemy = session.getEnemies().stream().anyMatch(c -> c.getId().equals(currentId));
        if (!isEnemy) return;

        List<Character> aliveAllies = session.getAllies().stream().filter(Character::isAlive).toList();
        if (aliveAllies.isEmpty()) {
            checkBattleEnd(session);
            return;
        }

        List<String> skillIds = current.getSkillIds();
        if (skillIds == null || skillIds.isEmpty()) {
            advanceTurn(session);
            return;
        }
        int maxE = current.getMaxEnergy() != null ? current.getMaxEnergy() : FALLBACK_MAX_ENERGY;
        int curE = current.getCurrentEnergy() != null ? current.getCurrentEnergy() : 0;
        List<String> usable = new ArrayList<>();
        for (String sid : skillIds) {
            Skill s = skillData.getById(sid);
            if (s == null) continue;
            if (s.getType() == SkillType.ULTIMATE && curE < maxE) continue;
            usable.add(sid);
        }
        if (usable.isEmpty()) {
            advanceTurn(session);
            return;
        }
        String skillId = usable.get(rng.nextInt(usable.size()));
        Skill skill = skillData.getById(skillId);
        if (skill == null) {
            advanceTurn(session);
            return;
        }
        Character target = aliveAllies.get(rng.nextInt(aliveAllies.size()));
        applyOneAction(session, currentId, skillId, target.getId());
    }

    /** 进入战斗时应用我方所有被动：编队内被动生效于全体友方，整场持续 */
    private void applyPassives(List<Character> allies) {
        for (Character ally : allies) {
            List<String> passiveIds = ally.getPassiveIds();
            if (passiveIds == null) continue;
            for (String pid : passiveIds) {
                Skill passive = skillData.getById(pid);
                if (passive == null || passive.getType() != SkillType.PASSIVE) continue;
                EffectType et = passive.getEffectType();
                Double ev = passive.getEffectValue();
                if (et == EffectType.BUFF_ATK_PCT && ev != null && ev != 0) {
                    double factor = 1.0 + ev / 100.0;
                    for (Character a : allies) {
                        a.setAttack(Math.max(1, (int) (a.getAttack() * factor)));
                    }
                } else if (et == EffectType.BUFF_DEF_PCT && ev != null && ev != 0) {
                    double factor = 1.0 + ev / 100.0;
                    for (Character a : allies) {
                        a.setDefense(Math.max(0, (int) (a.getDefense() * factor)));
                    }
                } else if (et == EffectType.START_ENERGY && ev != null && ev != 0) {
                    int add = ev.intValue();
                    int maxE = ally.getMaxEnergy() != null ? ally.getMaxEnergy() : FALLBACK_MAX_ENERGY;
                    int cur = ally.getCurrentEnergy() != null ? ally.getCurrentEnergy() : 0;
                    ally.setCurrentEnergy(Math.min(maxE, cur + add));
                }
            }
        }
    }

    private Character copyCharacter(Character c) {
        int maxEnergy = c.getMaxEnergy() != null ? c.getMaxEnergy() : FALLBACK_MAX_ENERGY;
        int atk = c.getAttack();
        int def = c.getDefense();
        return Character.builder()
                .id(c.getId())
                .name(c.getName())
                .element(c.getElement())
                .level(c.getLevel())
                .currentExp(c.getCurrentExp())
                .expToNext(c.getExpToNext())
                .maxHp(c.getMaxHp())
                .currentHp(c.getCurrentHp())
                .attack(atk)
                .defense(def)
                .baseAttack(atk)
                .baseDefense(def)
                .speed(c.getSpeed())
                .maxEnergy(maxEnergy)
                .currentEnergy(0)
                .portraitUrl(c.getPortraitUrl())
                .skillIds(c.getSkillIds() != null ? new ArrayList<>(c.getSkillIds()) : new ArrayList<>())
                .passiveIds(c.getPassiveIds() != null ? new ArrayList<>(c.getPassiveIds()) : new ArrayList<>())
                .drops(c.getDrops() != null ? new ArrayList<>(c.getDrops()) : new ArrayList<>())
                .critRate(c.getCritRate())
                .critDamage(c.getCritDamage())
                .expOnDeath(c.getExpOnDeath())
                .build();
    }

    private List<String> computeTurnOrder(List<Character> units) {
        return units.stream()
                .sorted(Comparator.comparingInt(Character::getSpeed).reversed())
                .map(Character::getId)
                .toList();
    }

    private Character findCharacter(BattleSession session, String id) {
        for (Character c : session.getAllies()) {
            if (id.equals(c.getId())) return c;
        }
        for (Character c : session.getEnemies()) {
            if (id.equals(c.getId())) return c;
        }
        return null;
    }

    private int calculateDamage(Character attacker, Character defender, Skill skill) {
        return calculateDamageWithMultiplier(attacker, defender, skill.getDamageMultiplier());
    }

    private int calculateDamageWithMultiplier(Character attacker, Character defender, double multiplier) {
        double base = attacker.getAttack() * multiplier;
        double reduction = 1.0 - (defender.getDefense() / (defender.getDefense() + 200.0));
        return Math.max(1, (int) (base * reduction));
    }

    private void advanceTurn(BattleSession session) {
        int next = session.getCurrentActorIndex() + 1;
        if (next >= session.getTurnOrder().size()) {
            session.setCurrentRound(session.getCurrentRound() + 1);
            session.setCurrentActorIndex(0);
            session.setTurnOrder(computeTurnOrder(collectAlive(session)));
        } else {
            session.setCurrentActorIndex(next);
        }
    }

    private List<Character> collectAlive(BattleSession session) {
        List<Character> list = new ArrayList<>();
        session.getAllies().stream().filter(Character::isAlive).forEach(list::add);
        session.getEnemies().stream().filter(Character::isAlive).forEach(list::add);
        return list;
    }

    private void checkBattleEnd(BattleSession session) {
        boolean alliesAlive = session.getAllies().stream().anyMatch(Character::isAlive);
        boolean enemiesAlive = session.getEnemies().stream().anyMatch(Character::isAlive);
        if (!enemiesAlive) {
            session.setStatus(BattleSession.BattleStatus.VICTORY);
            session.getBattleLog().add("战斗胜利！");
            List<DropItem> drops = collectDropsFromDefeated(session);
            session.setBattleDrops(drops);
            Long uid = session.getUserId();
            if (uid != null) {
                for (DropItem d : drops) {
                    if (d == null) continue;
                    if ("drop-mora".equals(d.getId())) {
                        playerProfileService.addMora(uid, d.getQuantity());
                    } else {
                        inventoryService.addItem(uid, d.getId(), d.getQuantity());
                    }
                }
            }
            int battleExp = session.getEnemies().stream()
                    .filter(e -> e.getCurrentHp() <= 0 && e.getExpOnDeath() != null)
                    .mapToInt(Character::getExpOnDeath)
                    .sum();
            session.setBattleExp(battleExp);
            if (uid != null && battleExp > 0) {
                playerProfileService.addStoredExp(uid, battleExp);
            }
        } else if (!alliesAlive) {
            session.setStatus(BattleSession.BattleStatus.DEFEAT);
            session.getBattleLog().add("战斗失败…");
        }
    }

    /** 从本场被击败的敌人身上汇总掉落物（同 id 叠加数量） */
    private List<DropItem> collectDropsFromDefeated(BattleSession session) {
        Map<String, Integer> qtyById = new LinkedHashMap<>();
        Map<String, String> nameById = new LinkedHashMap<>();
        for (Character enemy : session.getEnemies()) {
            if (enemy.getCurrentHp() <= 0 && enemy.getDrops() != null) {
                for (DropItem d : enemy.getDrops()) {
                    if (d == null) continue;
                    qtyById.merge(d.getId(), d.getQuantity(), Integer::sum);
                    nameById.putIfAbsent(d.getId(), d.getName());
                }
            }
        }
        List<DropItem> result = new ArrayList<>();
        for (Map.Entry<String, Integer> e : qtyById.entrySet()) {
            result.add(DropItem.builder()
                    .id(e.getKey())
                    .name(nameById.get(e.getKey()))
                    .quantity(e.getValue())
                    .build());
        }
        return result;
    }
}
