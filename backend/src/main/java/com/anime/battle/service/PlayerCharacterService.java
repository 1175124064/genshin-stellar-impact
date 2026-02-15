package com.anime.battle.service;

import com.anime.battle.dto.EquipmentBonuses;
import com.anime.battle.entity.AllyCharacterPO;
import com.anime.battle.entity.PlayerCharacterPO;
import com.anime.battle.entity.PlayerTeamSlotPO;
import com.anime.battle.mapper.AllyCharacterMapper;
import com.anime.battle.mapper.CharacterLevelConfigMapper;
import com.anime.battle.mapper.PlayerCharacterMapper;
import com.anime.battle.mapper.PlayerTeamSlotMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 玩家拥有角色与配队
 */
@Service
public class PlayerCharacterService {

    private static final String[] STARTER_CODES = { "char-001", "char-002", "char-003" };
    private static final int MAX_LEVEL = 100;

    private final PlayerCharacterMapper playerCharacterMapper;
    private final PlayerTeamSlotMapper playerTeamSlotMapper;
    private final AllyCharacterMapper allyCharacterMapper;
    private final CharacterLevelConfigMapper characterLevelConfigMapper;
    private final PlayerProfileService playerProfileService;
    private final EquipmentService equipmentService;

    public PlayerCharacterService(PlayerCharacterMapper playerCharacterMapper,
                                   PlayerTeamSlotMapper playerTeamSlotMapper,
                                   AllyCharacterMapper allyCharacterMapper,
                                   CharacterLevelConfigMapper characterLevelConfigMapper,
                                   PlayerProfileService playerProfileService,
                                   EquipmentService equipmentService) {
        this.playerCharacterMapper = playerCharacterMapper;
        this.playerTeamSlotMapper = playerTeamSlotMapper;
        this.allyCharacterMapper = allyCharacterMapper;
        this.characterLevelConfigMapper = characterLevelConfigMapper;
        this.playerProfileService = playerProfileService;
        this.equipmentService = equipmentService;
    }

    /** 确保用户拥有初始角色（旅行者、派蒙）并初始化 4 个配队槽 */
    @Transactional
    public void ensureUserHasStarterCharacters(Long userId) {
        if (userId == null) return;
        List<PlayerCharacterPO> existing = playerCharacterMapper.selectByUserId(userId);
        if (!existing.isEmpty()) return;

        List<Long> insertedIds = new ArrayList<>();
        for (String code : STARTER_CODES) {
            AllyCharacterPO template = allyCharacterMapper.selectByCode(code);
            if (template == null) continue;
            PlayerCharacterPO po = new PlayerCharacterPO();
            po.setUserId(userId);
            po.setCharacterCode(template.getCode());
            po.setName(template.getName());
            po.setElement(template.getElement());
            po.setWeaponType(template.getWeaponType());
            po.setLevel(template.getLevel() != null ? template.getLevel() : 1);
            po.setCurrentExp(template.getCurrentExp() != null ? template.getCurrentExp() : 0);
            po.setMaxHp(template.getMaxHp() != null ? template.getMaxHp() : 0);
            po.setAttack(template.getAttack() != null ? template.getAttack() : 0);
            po.setDefense(template.getDefense() != null ? template.getDefense() : 0);
            po.setSpeed(template.getSpeed() != null ? template.getSpeed() : 0);
            po.setPortraitUrl(template.getPortraitUrl());
            po.setSkillIds(template.getSkillIds());
            po.setCritRate(template.getCritRate() != null ? template.getCritRate() : 0.3);
            po.setCritDamage(template.getCritDamage() != null ? template.getCritDamage() : 0.5);
            playerCharacterMapper.insert(po);
            insertedIds.add(po.getId());
        }

        for (int i = 1; i <= 4; i++) {
            Long charId = (i <= insertedIds.size()) ? insertedIds.get(i - 1) : null;
            playerTeamSlotMapper.replaceSlot(userId, i, charId);
        }
    }

    /** 获取当前用户拥有的所有角色（含技能 ID、被动 ID；属性按模板基础值 + 等级成长计算） */
    public List<Map<String, Object>> getMyCharacters(Long userId) {
        if (userId == null) return List.of();
        List<PlayerCharacterPO> list = playerCharacterMapper.selectByUserId(userId);
        return list.stream().map(po -> {
            int level = po.getLevel() != null ? po.getLevel() : 1;
            Integer expToNextVal = characterLevelConfigMapper.selectExpToNext(level);
            int expToNext = expToNextVal != null ? expToNextVal : 0;
            AllyCharacterPO template = po.getCharacterCode() != null ? allyCharacterMapper.selectByCode(po.getCharacterCode()) : null;
            List<String> skillIds = parseIds(template != null ? template.getSkillIds() : po.getSkillIds());
            List<String> passiveIds = parseIds(template != null ? template.getPassiveIds() : null);
            int baseMaxHp = statAtLevel(template, po, level, true, 0);
            int baseAttack = statAtLevel(template, po, level, false, 1);
            int baseDefense = statAtLevel(template, po, level, false, 2);
            int baseSpeed = statAtLevel(template, po, level, false, 3);
            double baseCritRate = template != null && template.getCritRate() != null ? template.getCritRate() : (po.getCritRate() != null ? po.getCritRate() : 0.3);
            double baseCritDamage = template != null && template.getCritDamage() != null ? template.getCritDamage() : (po.getCritDamage() != null ? po.getCritDamage() : 0.5);
            EquipmentBonuses bonus = equipmentService.getEquipmentBonuses(po.getId());
            int maxHp = baseMaxHp + bonus.getHp();
            int attack = baseAttack + bonus.getAttack();
            int defense = baseDefense + bonus.getDefense();
            int speed = baseSpeed + bonus.getSpeed();
            double critRate = baseCritRate + bonus.getCritRate();
            double critDamage = baseCritDamage + bonus.getCritDamage();
            Map<String, Object> m = new java.util.HashMap<>(Map.ofEntries(
                    Map.entry("id", po.getId()),
                    Map.entry("characterCode", po.getCharacterCode() != null ? po.getCharacterCode() : ""),
                    Map.entry("name", po.getName()),
                    Map.entry("element", po.getElement() != null ? po.getElement() : ""),
                    Map.entry("weaponType", template != null && template.getWeaponType() != null ? template.getWeaponType() : (po.getWeaponType() != null ? po.getWeaponType() : "")),
                    Map.entry("level", level),
                    Map.entry("currentExp", po.getCurrentExp() != null ? po.getCurrentExp() : 0),
                    Map.entry("expToNext", expToNext),
                    Map.entry("maxHp", maxHp),
                    Map.entry("attack", attack),
                    Map.entry("defense", defense),
                    Map.entry("speed", speed),
                    Map.entry("critRate", critRate),
                    Map.entry("critDamage", critDamage),
                    Map.entry("portraitUrl", po.getPortraitUrl() != null ? po.getPortraitUrl() : "")
            ));
            m.put("skillIds", skillIds);
            m.put("passiveIds", passiveIds != null ? passiveIds : List.of());
            return m;
        }).collect(Collectors.toList());
    }

    /** 按等级计算属性：优先用模板基础值，否则用 po 的；0=hp 1=atk 2=def 3=spd */
    private static int statAtLevel(AllyCharacterPO template, PlayerCharacterPO po, int level, boolean isHp, int which) {
        int base;
        if (isHp) {
            base = template != null && template.getMaxHp() != null ? template.getMaxHp() : (po.getMaxHp() != null ? po.getMaxHp() : 0);
        } else if (which == 1) {
            base = template != null && template.getAttack() != null ? template.getAttack() : (po.getAttack() != null ? po.getAttack() : 0);
        } else if (which == 2) {
            base = template != null && template.getDefense() != null ? template.getDefense() : (po.getDefense() != null ? po.getDefense() : 0);
        } else {
            base = template != null && template.getSpeed() != null ? template.getSpeed() : (po.getSpeed() != null ? po.getSpeed() : 0);
        }
        return CharacterDataService.computeStatAtLevel(base, level);
    }

    private static List<String> parseIds(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        List<String> list = new ArrayList<>();
        for (String s : csv.split(",")) {
            String t = s.trim();
            if (!t.isEmpty()) list.add(t);
        }
        return list;
    }

    /** 获取当前用户配队（4 个槽位，每槽可为空或角色信息） */
    public List<Map<String, Object>> getMyTeam(Long userId) {
        if (userId == null) return List.of();
        ensureUserHasStarterCharacters(userId);
        List<PlayerTeamSlotPO> slots = playerTeamSlotMapper.selectByUserId(userId);
        Map<Integer, Long> slotToId = new java.util.HashMap<>();
        for (PlayerTeamSlotPO s : slots) {
            if (s.getSlotIndex() != null) {
                slotToId.put(s.getSlotIndex(), s.getPlayerCharacterId());
            }
        }
        List<PlayerCharacterPO> allChars = playerCharacterMapper.selectByUserId(userId);
        Map<Long, PlayerCharacterPO> charMap = allChars.stream().collect(Collectors.toMap(PlayerCharacterPO::getId, c -> c));

        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            Long pcId = slotToId.get(i);
            Map<String, Object> slot = new java.util.HashMap<>();
            slot.put("slotIndex", i);
            slot.put("playerCharacterId", pcId);
            if (pcId != null) {
                PlayerCharacterPO po = charMap.get(pcId);
                if (po != null) {
                    int level = po.getLevel() != null ? po.getLevel() : 1;
                    Integer expToNext = characterLevelConfigMapper.selectExpToNext(level);
                    AllyCharacterPO template = po.getCharacterCode() != null ? allyCharacterMapper.selectByCode(po.getCharacterCode()) : null;
                    int maxHp = statAtLevel(template, po, level, true, 0);
                    int attack = statAtLevel(template, po, level, false, 1);
                    int defense = statAtLevel(template, po, level, false, 2);
                    int speed = statAtLevel(template, po, level, false, 3);
                    String charWeaponType = template != null && template.getWeaponType() != null ? template.getWeaponType() : (po.getWeaponType() != null ? po.getWeaponType() : "");
                    slot.put("character", Map.<String, Object>ofEntries(
                            Map.entry("id", po.getId()),
                            Map.entry("characterCode", po.getCharacterCode()),
                            Map.entry("name", po.getName()),
                            Map.entry("element", po.getElement() != null ? po.getElement() : ""),
                            Map.entry("weaponType", charWeaponType),
                            Map.entry("level", level),
                            Map.entry("currentExp", po.getCurrentExp() != null ? po.getCurrentExp() : 0),
                            Map.entry("expToNext", expToNext != null ? expToNext : 0),
                            Map.entry("maxHp", maxHp),
                            Map.entry("attack", attack),
                            Map.entry("defense", defense),
                            Map.entry("speed", speed),
                            Map.entry("portraitUrl", po.getPortraitUrl() != null ? po.getPortraitUrl() : "")
                    ));
                }
            } else {
                slot.put("character", null);
            }
            result.add(slot);
        }
        return result;
    }

    /** 保存配队：slots 为 [{ slotIndex, playerCharacterId }, ...]，至少 1 位最多 4 位上阵 */
    @Transactional
    public void saveTeam(Long userId, List<Map<String, Object>> slots) {
        if (userId == null) return;
        List<Long> filled = new ArrayList<>();
        for (Map<String, Object> s : slots) {
            Integer idx = (Integer) s.get("slotIndex");
            Object idObj = s.get("playerCharacterId");
            Long pcId = idObj == null ? null : (idObj instanceof Number ? ((Number) idObj).longValue() : Long.parseLong(idObj.toString()));
            if (idx != null && idx >= 1 && idx <= 4 && pcId != null) filled.add(pcId);
        }
        if (filled.isEmpty()) throw new IllegalArgumentException("至少需要上阵 1 位角色");
        if (filled.size() > 4) throw new IllegalArgumentException("最多上阵 4 位角色");
        for (Map<String, Object> s : slots) {
            Integer idx = (Integer) s.get("slotIndex");
            Object idObj = s.get("playerCharacterId");
            Long pcId = idObj == null ? null : (idObj instanceof Number ? ((Number) idObj).longValue() : Long.parseLong(idObj.toString()));
            if (idx != null && idx >= 1 && idx <= 4)
                playerTeamSlotMapper.replaceSlot(userId, idx, pcId);
        }
    }

    /** 按玩家角色 id 加载（用于战斗），校验归属 */
    public PlayerCharacterPO getByIdAndUserId(Long id, Long userId) {
        if (id == null || userId == null) return null;
        return playerCharacterMapper.selectByIdAndUserId(id, userId);
    }

    /**
     * 使用账号积累经验给角色添加经验并升级；不足时抛异常。
     * 返回包含是否升级、升级前后等级与属性的结果，供前端展示升级弹窗。
     */
    @Transactional
    public Map<String, Object> addExpToCharacter(Long userId, Long playerCharacterId, int amount) {
        if (userId == null || playerCharacterId == null || amount <= 0) {
            throw new IllegalArgumentException("参数无效");
        }
        if (!playerProfileService.consumeStoredExp(userId, amount)) {
            throw new IllegalArgumentException("积累经验不足");
        }
        PlayerCharacterPO po = playerCharacterMapper.selectByIdAndUserId(playerCharacterId, userId);
        if (po == null) {
            throw new IllegalArgumentException("角色不存在");
        }
        int oldLevel = po.getLevel() != null ? po.getLevel() : 1;
        int level = oldLevel;
        int current = po.getCurrentExp() != null ? po.getCurrentExp() : 0;
        current += amount;
        AllyCharacterPO template = po.getCharacterCode() != null ? allyCharacterMapper.selectByCode(po.getCharacterCode()) : null;
        EquipmentBonuses equipment = equipmentService.getEquipmentBonuses(po.getId());
        Map<String, Object> previousStats = buildStatsForLevel(template, po, oldLevel, equipment);

        while (level < MAX_LEVEL) {
            Integer expToNext = characterLevelConfigMapper.selectExpToNext(level);
            if (expToNext == null || current < expToNext) break;
            current -= expToNext;
            level++;
        }
        if (level >= MAX_LEVEL) current = 0;
        po.setLevel(level);
        po.setCurrentExp(current);
        playerCharacterMapper.updateLevelExp(po);

        Map<String, Object> newStats = buildStatsForLevel(template, po, level, equipment);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("levelUp", level > oldLevel);
        result.put("previousLevel", oldLevel);
        result.put("newLevel", level);
        result.put("previousStats", previousStats);
        result.put("newStats", newStats);
        result.put("character", Map.of(
                "id", po.getId(),
                "characterCode", po.getCharacterCode() != null ? po.getCharacterCode() : "",
                "name", po.getName() != null ? po.getName() : "",
                "portraitUrl", po.getPortraitUrl() != null ? po.getPortraitUrl() : ""
        ));
        return result;
    }

    /** 按等级 + 装备加成计算属性快照（用于升级前后对比） */
    private Map<String, Object> buildStatsForLevel(AllyCharacterPO template, PlayerCharacterPO po, int level, EquipmentBonuses bonus) {
        int baseMaxHp = statAtLevel(template, po, level, true, 0);
        int baseAttack = statAtLevel(template, po, level, false, 1);
        int baseDefense = statAtLevel(template, po, level, false, 2);
        int baseSpeed = statAtLevel(template, po, level, false, 3);
        double baseCritRate = template != null && template.getCritRate() != null ? template.getCritRate() : (po.getCritRate() != null ? po.getCritRate() : 0.3);
        double baseCritDamage = template != null && template.getCritDamage() != null ? template.getCritDamage() : (po.getCritDamage() != null ? po.getCritDamage() : 0.5);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("level", level);
        m.put("maxHp", baseMaxHp + bonus.getHp());
        m.put("attack", baseAttack + bonus.getAttack());
        m.put("defense", baseDefense + bonus.getDefense());
        m.put("speed", baseSpeed + bonus.getSpeed());
        m.put("critRate", baseCritRate + bonus.getCritRate());
        m.put("critDamage", baseCritDamage + bonus.getCritDamage());
        return m;
    }
}
