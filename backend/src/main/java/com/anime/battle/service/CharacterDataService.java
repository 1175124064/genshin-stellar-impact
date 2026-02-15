package com.anime.battle.service;

import com.anime.battle.entity.AllyCharacterPO;
import com.anime.battle.entity.Character;
import com.anime.battle.entity.DropItem;
import com.anime.battle.entity.PlayerCharacterPO;
import com.anime.battle.entity.MonsterDropPO;
import com.anime.battle.entity.MonsterPO;
import com.anime.battle.mapper.AllyCharacterMapper;
import com.anime.battle.mapper.CharacterLevelConfigMapper;
import com.anime.battle.mapper.MonsterDropMapper;
import com.anime.battle.mapper.MonsterMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色数据服务（从 MySQL 角色表、怪物表加载，通过 MyBatis 访问）
 * 账号角色属性 = 基础值（ally_character）× 等级成长，每级提升基础值的 2/33。
 * 能量上限以 DB max_energy 为准，不同角色可不同（如 60、100）；仅当未配置时使用默认值。
 */
@Service
public class CharacterDataService {

    /** 仅当 DB 未配置 max_energy 时使用；正常应从 ally_character / monster 表读取 */
    private static final int FALLBACK_MAX_ENERGY = 100;

    /** 按等级计算属性：基础值 × (1 + (level-1)×2/33)，四舍五入 */
    public static int computeStatAtLevel(int baseValue, int level) {
        if (level < 1) return baseValue;
        return (int) Math.round(baseValue * (1 + (level - 1) * 2.0 / 33));
    }

    private final AllyCharacterMapper allyCharacterMapper;
    private final MonsterMapper monsterMapper;
    private final MonsterDropMapper monsterDropMapper;
    private final CharacterLevelConfigMapper characterLevelConfigMapper;

    public CharacterDataService(AllyCharacterMapper allyCharacterMapper,
                                MonsterMapper monsterMapper,
                                MonsterDropMapper monsterDropMapper,
                                CharacterLevelConfigMapper characterLevelConfigMapper) {
        this.allyCharacterMapper = allyCharacterMapper;
        this.monsterMapper = monsterMapper;
        this.monsterDropMapper = monsterDropMapper;
        this.characterLevelConfigMapper = characterLevelConfigMapper;
    }

    public Character getById(String id) {
        if (id == null) return null;
        if (id.startsWith("char-")) {
            AllyCharacterPO po = allyCharacterMapper.selectByCode(id);
            return po == null ? null : toCharacter(po, po.getMaxHp());
        }
        if (id.startsWith("enemy-")) {
            MonsterPO po = monsterMapper.selectByCode(id);
            if (po == null) return null;
            List<DropItem> drops = monsterDropMapper.selectByMonsterId(po.getId()).stream()
                    .map(this::toDropItem)
                    .collect(Collectors.toList());
            return toCharacter(po, po.getMaxHp(), drops);
        }
        return null;
    }

    /** 从玩家拥有角色构建战斗用 Character；属性按模板基础值 + 等级成长(每级+基础×2/33) 计算 */
    public Character characterFromPlayerCharacter(PlayerCharacterPO po) {
        if (po == null) return null;
        int level = po.getLevel() != null ? po.getLevel() : 1;
        Integer expToNext = characterLevelConfigMapper.selectExpToNext(level);
        if (expToNext == null) expToNext = 0;
        int maxEnergy = FALLBACK_MAX_ENERGY;
        AllyCharacterPO template = po.getCharacterCode() != null ? allyCharacterMapper.selectByCode(po.getCharacterCode()) : null;
        if (template != null && template.getMaxEnergy() != null) maxEnergy = template.getMaxEnergy();
        int baseHp = template != null && template.getMaxHp() != null ? template.getMaxHp() : (po.getMaxHp() != null ? po.getMaxHp() : 0);
        int baseAtk = template != null && template.getAttack() != null ? template.getAttack() : (po.getAttack() != null ? po.getAttack() : 0);
        int baseDef = template != null && template.getDefense() != null ? template.getDefense() : (po.getDefense() != null ? po.getDefense() : 0);
        int baseSpd = template != null && template.getSpeed() != null ? template.getSpeed() : (po.getSpeed() != null ? po.getSpeed() : 0);
        int maxHp = computeStatAtLevel(baseHp, level);
        return Character.builder()
                .id("pc-" + po.getId())
                .name(po.getName())
                .element(po.getElement())
                .level(level)
                .currentExp(po.getCurrentExp() != null ? po.getCurrentExp() : 0)
                .expToNext(expToNext)
                .maxHp(maxHp)
                .currentHp(maxHp)
                .attack(computeStatAtLevel(baseAtk, level))
                .defense(computeStatAtLevel(baseDef, level))
                .speed(computeStatAtLevel(baseSpd, level))
                .maxEnergy(maxEnergy)
                .currentEnergy(0)
                .portraitUrl(po.getPortraitUrl())
                .skillIds(parseSkillIds(po.getSkillIds()))
                .passiveIds(template != null ? parsePassiveIds(template.getPassiveIds()) : List.of())
                .drops(Collections.emptyList())
                .critRate(po.getCritRate() != null ? po.getCritRate() : 0.3)
                .critDamage(po.getCritDamage() != null ? po.getCritDamage() : 0.5)
                .build();
    }

    public List<Character> listAll() {
        List<Character> list = new ArrayList<>();
        List<AllyCharacterPO> allies = allyCharacterMapper.selectAll();
        if (allies != null) {
            for (AllyCharacterPO po : allies) {
                list.add(toCharacter(po, po.getMaxHp()));
            }
        }
        List<MonsterPO> monsters = monsterMapper.selectAll();
        if (monsters != null) {
            for (MonsterPO po : monsters) {
                List<DropItem> drops = monsterDropMapper.selectByMonsterId(po.getId() != null ? po.getId() : 0L).stream()
                        .map(this::toDropItem)
                        .collect(Collectors.toList());
                list.add(toCharacter(po, po.getMaxHp(), drops));
            }
        }
        return list;
    }

    private Character toCharacter(AllyCharacterPO po, int currentHp) {
        return toCharacter(po, currentHp, null);
    }

    private Character toCharacter(AllyCharacterPO po, int currentHp, List<DropItem> drops) {
        int level = po.getLevel() != null ? po.getLevel() : 1;
        Integer expToNext = characterLevelConfigMapper.selectExpToNext(level);
        if (expToNext == null) expToNext = 0;
        return Character.builder()
                .id(po.getCode())
                .name(po.getName())
                .element(po.getElement())
                .level(level)
                .currentExp(po.getCurrentExp() != null ? po.getCurrentExp() : 0)
                .expToNext(expToNext)
                .maxHp(po.getMaxHp() != null ? po.getMaxHp() : 0)
                .currentHp(currentHp)
                .attack(po.getAttack() != null ? po.getAttack() : 0)
                .defense(po.getDefense() != null ? po.getDefense() : 0)
                .speed(po.getSpeed() != null ? po.getSpeed() : 0)
                .maxEnergy(po.getMaxEnergy() != null ? po.getMaxEnergy() : FALLBACK_MAX_ENERGY)
                .currentEnergy(0)
                .portraitUrl(po.getPortraitUrl())
                .skillIds(parseSkillIds(po.getSkillIds()))
                .passiveIds(parsePassiveIds(po.getPassiveIds()))
                .drops(drops != null ? drops : Collections.emptyList())
                .critRate(po.getCritRate() != null ? po.getCritRate() : 0.3)
                .critDamage(po.getCritDamage() != null ? po.getCritDamage() : 0.5)
                .build();
    }

    private Character toCharacter(MonsterPO po, int currentHp, List<DropItem> drops) {
        return Character.builder()
                .id(po.getCode())
                .name(po.getName())
                .element(po.getElement())
                .maxHp(po.getMaxHp() != null ? po.getMaxHp() : 0)
                .currentHp(currentHp)
                .attack(po.getAttack() != null ? po.getAttack() : 0)
                .defense(po.getDefense() != null ? po.getDefense() : 0)
                .speed(po.getSpeed() != null ? po.getSpeed() : 0)
                .maxEnergy(po.getMaxEnergy() != null ? po.getMaxEnergy() : FALLBACK_MAX_ENERGY)
                .currentEnergy(0)
                .portraitUrl(po.getPortraitUrl())
                .skillIds(parseSkillIds(po.getSkillIds()))
                .passiveIds(parsePassiveIds(po.getPassiveIds()))
                .drops(drops != null ? drops : Collections.emptyList())
                .critRate(po.getCritRate() != null ? po.getCritRate() : 0.3)
                .critDamage(po.getCritDamage() != null ? po.getCritDamage() : 0.5)
                .expOnDeath(po.getExpOnDeath() != null ? po.getExpOnDeath() : 0)
                .build();
    }

    private List<String> parsePassiveIds(String passiveIds) {
        if (passiveIds == null || passiveIds.isBlank()) return List.of();
        List<String> list = new ArrayList<>();
        for (String s : passiveIds.split(",")) {
            String t = s.trim();
            if (!t.isEmpty()) list.add(t);
        }
        return list;
    }

    private List<String> parseSkillIds(String skillIds) {
        if (skillIds == null || skillIds.isBlank()) {
            return List.of("skill-basic", "skill-skill", "skill-ultimate");
        }
        List<String> list = new ArrayList<>();
        for (String s : skillIds.split(",")) {
            String t = s.trim();
            if (!t.isEmpty()) list.add(t);
        }
        return list.isEmpty() ? List.of("skill-basic", "skill-skill", "skill-ultimate") : list;
    }

    private DropItem toDropItem(MonsterDropPO po) {
        return DropItem.builder()
                .id(po.getItemId())
                .name(po.getItemName())
                .quantity(po.getQuantity() != null ? po.getQuantity() : 0)
                .build();
    }
}
