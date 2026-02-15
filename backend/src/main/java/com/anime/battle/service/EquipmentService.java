package com.anime.battle.service;

import com.anime.battle.dto.EquipmentBonuses;
import com.anime.battle.entity.*;
import com.anime.battle.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 装备：武器/圣遗物模板、玩家实例、角色装配与卸下
 */
@Service
public class EquipmentService {

    /** 武器副属性池：攻击、防御、速度、暴击率、暴击伤害 */
    private static final String[] WEAPON_SUB_STAT_TYPES = { "attack", "defense", "speed", "crit_rate", "crit_damage" };
    /** 圣遗物副属性池（含生命） */
    private static final String[] ARTIFACT_SUB_STAT_TYPES = { "attack", "defense", "speed", "hp", "crit_rate", "crit_damage" };

    private final WeaponTemplateMapper weaponTemplateMapper;
    private final ArtifactTemplateMapper artifactTemplateMapper;
    private final WeaponInstanceMapper weaponInstanceMapper;
    private final ArtifactInstanceMapper artifactInstanceMapper;
    private final CharacterEquipmentMapper characterEquipmentMapper;
    private final PlayerCharacterMapper playerCharacterMapper;
    private final AllyCharacterMapper allyCharacterMapper;

    public EquipmentService(WeaponTemplateMapper weaponTemplateMapper,
                           ArtifactTemplateMapper artifactTemplateMapper,
                           WeaponInstanceMapper weaponInstanceMapper,
                           ArtifactInstanceMapper artifactInstanceMapper,
                           CharacterEquipmentMapper characterEquipmentMapper,
                           PlayerCharacterMapper playerCharacterMapper,
                           AllyCharacterMapper allyCharacterMapper) {
        this.weaponTemplateMapper = weaponTemplateMapper;
        this.artifactTemplateMapper = artifactTemplateMapper;
        this.weaponInstanceMapper = weaponInstanceMapper;
        this.artifactInstanceMapper = artifactInstanceMapper;
        this.characterEquipmentMapper = characterEquipmentMapper;
        this.playerCharacterMapper = playerCharacterMapper;
        this.allyCharacterMapper = allyCharacterMapper;
    }

    public List<Map<String, Object>> getWeaponTemplates() {
        List<WeaponTemplatePO> list = weaponTemplateMapper.selectAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (WeaponTemplatePO t : list) {
            result.add(toTemplateMap(t.getName(), t.getRarity(), t.getMainStatType(), t.getMainStatValue(), t.getIconPath(), null, t.getId(), t.getCode()));
        }
        return result;
    }

    public List<Map<String, Object>> getArtifactTemplates() {
        List<ArtifactTemplatePO> list = artifactTemplateMapper.selectAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (ArtifactTemplatePO t : list) {
            Map<String, Object> m = toTemplateMap(t.getName(), t.getRarity(), t.getMainStatType(), t.getMainStatValue(), t.getIconPath(), t.getSlot(), t.getId(), t.getCode());
            result.add(m);
        }
        return result;
    }

    private Map<String, Object> toTemplateMap(String name, String rarity, String mainStatType, Double mainStatValue, String iconPath, String slot, Long id, String code) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("code", code);
        m.put("name", name);
        m.put("rarity", rarity);
        m.put("mainStatType", mainStatType);
        m.put("mainStatValue", mainStatValue != null ? mainStatValue : 0);
        m.put("iconPath", iconPath);
        if (slot != null) m.put("slot", slot);
        return m;
    }

    /** 我的武器实例列表（含模板名、主属性、4 条副属性） */
    public List<Map<String, Object>> getMyWeaponInstances(Long userId) {
        if (userId == null) return List.of();
        List<WeaponInstancePO> list = weaponInstanceMapper.selectByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (WeaponInstancePO inst : list) {
            WeaponTemplatePO t = inst.getTemplateId() != null ? weaponTemplateMapper.selectById(inst.getTemplateId()) : null;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", inst.getId());
            m.put("templateId", inst.getTemplateId());
            m.put("name", t != null ? t.getName() : "未知武器");
            m.put("weaponType", t != null ? t.getWeaponType() : null);
            m.put("rarity", t != null ? t.getRarity() : "普通");
            m.put("iconPath", t != null ? t.getIconPath() : null);
            m.put("mainStatType", t != null ? t.getMainStatType() : null);
            m.put("mainStatValue", t != null ? (t.getMainStatValue() != null ? t.getMainStatValue() : 0) : 0);
            m.put("subStats", subStatsList(inst.getSub1Type(), inst.getSub1Value(), inst.getSub2Type(), inst.getSub2Value(), inst.getSub3Type(), inst.getSub3Value(), inst.getSub4Type(), inst.getSub4Value()));
            result.add(m);
        }
        return result;
    }

    /** 我的圣遗物实例列表（含模板名、部位、主属性、4 条副属性） */
    public List<Map<String, Object>> getMyArtifactInstances(Long userId) {
        if (userId == null) return List.of();
        List<ArtifactInstancePO> list = artifactInstanceMapper.selectByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (ArtifactInstancePO inst : list) {
            ArtifactTemplatePO t = inst.getTemplateId() != null ? artifactTemplateMapper.selectById(inst.getTemplateId()) : null;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", inst.getId());
            m.put("templateId", inst.getTemplateId());
            m.put("name", t != null ? t.getName() : "未知圣遗物");
            m.put("rarity", t != null ? t.getRarity() : "普通");
            m.put("slot", t != null ? t.getSlot() : null);
            m.put("iconPath", t != null ? t.getIconPath() : null);
            m.put("mainStatType", t != null ? t.getMainStatType() : null);
            m.put("mainStatValue", t != null ? (t.getMainStatValue() != null ? t.getMainStatValue() : 0) : 0);
            m.put("subStats", subStatsList(inst.getSub1Type(), inst.getSub1Value(), inst.getSub2Type(), inst.getSub2Value(), inst.getSub3Type(), inst.getSub3Value(), inst.getSub4Type(), inst.getSub4Value()));
            result.add(m);
        }
        return result;
    }

    private List<Map<String, Object>> subStatsList(String t1, Double v1, String t2, Double v2, String t3, Double v3, String t4, Double v4) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (t1 != null && v1 != null) list.add(Map.of("type", t1, "value", v1));
        if (t2 != null && v2 != null) list.add(Map.of("type", t2, "value", v2));
        if (t3 != null && v3 != null) list.add(Map.of("type", t3, "value", v3));
        if (t4 != null && v4 != null) list.add(Map.of("type", t4, "value", v4));
        return list;
    }

    /**
     * 汇总指定角色当前装备的属性加成（武器 + 四部位圣遗物的主属性与副属性之和）。
     * 穿戴时加在角色基础属性上，脱下时不加即恢复基础值。
     */
    public EquipmentBonuses getEquipmentBonuses(Long playerCharacterId) {
        EquipmentBonuses sum = new EquipmentBonuses(0, 0, 0, 0, 0, 0);
        if (playerCharacterId == null) return sum;
        CharacterEquipmentPO eq = characterEquipmentMapper.selectByPlayerCharacterId(playerCharacterId);
        if (eq == null) return sum;

        if (eq.getWeaponInstanceId() != null) {
            WeaponInstancePO wi = weaponInstanceMapper.selectById(eq.getWeaponInstanceId());
            if (wi != null) {
                WeaponTemplatePO wt = wi.getTemplateId() != null ? weaponTemplateMapper.selectById(wi.getTemplateId()) : null;
                addWeaponStats(sum, wt, wi);
            }
        }
        addArtifactStats(sum, eq.getArtifactHeadId());
        addArtifactStats(sum, eq.getArtifactHandsId());
        addArtifactStats(sum, eq.getArtifactBodyId());
        addArtifactStats(sum, eq.getArtifactFeetId());
        return sum;
    }

    private void addWeaponStats(EquipmentBonuses sum, WeaponTemplatePO t, WeaponInstancePO inst) {
        if (t != null) addStat(sum, t.getMainStatType(), t.getMainStatValue() != null ? t.getMainStatValue() : 0);
        addSubStat(sum, inst.getSub1Type(), inst.getSub1Value());
        addSubStat(sum, inst.getSub2Type(), inst.getSub2Value());
        addSubStat(sum, inst.getSub3Type(), inst.getSub3Value());
        addSubStat(sum, inst.getSub4Type(), inst.getSub4Value());
    }

    private void addArtifactStats(EquipmentBonuses sum, Long artifactId) {
        if (artifactId == null) return;
        ArtifactInstancePO inst = artifactInstanceMapper.selectById(artifactId);
        if (inst == null) return;
        ArtifactTemplatePO t = inst.getTemplateId() != null ? artifactTemplateMapper.selectById(inst.getTemplateId()) : null;
        if (t != null) addStat(sum, t.getMainStatType(), t.getMainStatValue() != null ? t.getMainStatValue() : 0);
        addSubStat(sum, inst.getSub1Type(), inst.getSub1Value());
        addSubStat(sum, inst.getSub2Type(), inst.getSub2Value());
        addSubStat(sum, inst.getSub3Type(), inst.getSub3Value());
        addSubStat(sum, inst.getSub4Type(), inst.getSub4Value());
    }

    private void addStat(EquipmentBonuses sum, String type, double value) {
        if (type == null) return;
        switch (type) {
            case "attack" -> sum.setAttack(sum.getAttack() + (int) value);
            case "defense" -> sum.setDefense(sum.getDefense() + (int) value);
            case "speed" -> sum.setSpeed(sum.getSpeed() + (int) value);
            case "hp" -> sum.setHp(sum.getHp() + (int) value);
            case "crit_rate" -> sum.setCritRate(sum.getCritRate() + value / 100.0);
            case "crit_damage" -> sum.setCritDamage(sum.getCritDamage() + value / 100.0);
            default -> {}
        }
    }

    private void addSubStat(EquipmentBonuses sum, String type, Double value) {
        if (type == null || value == null) return;
        addStat(sum, type, value);
    }

    /** 指定角色的当前装备（武器 + 四部位圣遗物），每项含完整属性 */
    public Map<String, Object> getCharacterEquipment(Long userId, Long playerCharacterId) {
        if (userId == null || playerCharacterId == null) return Map.of();
        PlayerCharacterPO pc = playerCharacterMapper.selectByIdAndUserId(playerCharacterId, userId);
        if (pc == null) return Map.of();
        CharacterEquipmentPO eq = characterEquipmentMapper.selectByPlayerCharacterId(playerCharacterId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("playerCharacterId", playerCharacterId);
        result.put("weapon", eq != null && eq.getWeaponInstanceId() != null ? weaponInstanceToMap(weaponInstanceMapper.selectById(eq.getWeaponInstanceId()), eq.getWeaponInstanceId(), userId) : null);
        result.put("artifactHead", slotArtifact(eq, eq != null ? eq.getArtifactHeadId() : null, userId));
        result.put("artifactHands", slotArtifact(eq, eq != null ? eq.getArtifactHandsId() : null, userId));
        result.put("artifactBody", slotArtifact(eq, eq != null ? eq.getArtifactBodyId() : null, userId));
        result.put("artifactFeet", slotArtifact(eq, eq != null ? eq.getArtifactFeetId() : null, userId));
        return result;
    }

    private Map<String, Object> slotArtifact(CharacterEquipmentPO eq, Long artifactId, Long userId) {
        if (artifactId == null) return null;
        ArtifactInstancePO inst = artifactInstanceMapper.selectById(artifactId);
        if (inst == null || !userId.equals(inst.getUserId())) return null;
        ArtifactTemplatePO t = inst.getTemplateId() != null ? artifactTemplateMapper.selectById(inst.getTemplateId()) : null;
        return artifactInstanceToMap(inst, t);
    }

    private Map<String, Object> weaponInstanceToMap(WeaponInstancePO inst, Long id, Long userId) {
        if (inst == null || !userId.equals(inst.getUserId())) return null;
        WeaponTemplatePO t = inst.getTemplateId() != null ? weaponTemplateMapper.selectById(inst.getTemplateId()) : null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("templateId", inst.getTemplateId());
        m.put("name", t != null ? t.getName() : "未知");
        m.put("rarity", t != null ? t.getRarity() : "普通");
        m.put("iconPath", t != null ? t.getIconPath() : null);
        m.put("mainStatType", t != null ? t.getMainStatType() : null);
        m.put("mainStatValue", t != null ? (t.getMainStatValue() != null ? t.getMainStatValue() : 0) : 0);
        m.put("subStats", subStatsList(inst.getSub1Type(), inst.getSub1Value(), inst.getSub2Type(), inst.getSub2Value(), inst.getSub3Type(), inst.getSub3Value(), inst.getSub4Type(), inst.getSub4Value()));
        return m;
    }

    private Map<String, Object> artifactInstanceToMap(ArtifactInstancePO inst, ArtifactTemplatePO t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", inst.getId());
        m.put("templateId", inst.getTemplateId());
        m.put("name", t != null ? t.getName() : "未知");
        m.put("rarity", t != null ? t.getRarity() : "普通");
        m.put("slot", t != null ? t.getSlot() : null);
        m.put("iconPath", t != null ? t.getIconPath() : null);
        m.put("mainStatType", t != null ? t.getMainStatType() : null);
        m.put("mainStatValue", t != null ? (t.getMainStatValue() != null ? t.getMainStatValue() : 0) : 0);
        m.put("subStats", subStatsList(inst.getSub1Type(), inst.getSub1Value(), inst.getSub2Type(), inst.getSub2Value(), inst.getSub3Type(), inst.getSub3Value(), inst.getSub4Type(), inst.getSub4Value()));
        return m;
    }

    @Transactional
    public void equipWeapon(Long userId, Long playerCharacterId, Long weaponInstanceId) {
        if (userId == null || playerCharacterId == null) return;
        PlayerCharacterPO pc = playerCharacterMapper.selectByIdAndUserId(playerCharacterId, userId);
        if (pc == null) return;
        if (weaponInstanceId != null) {
            WeaponInstancePO wi = weaponInstanceMapper.selectById(weaponInstanceId);
            if (wi == null || !userId.equals(wi.getUserId())) return;
            WeaponTemplatePO wt = weaponTemplateMapper.selectById(wi.getTemplateId());
            if (wt != null && wt.getWeaponType() != null) {
                String charWeaponType = pc.getWeaponType();
                AllyCharacterPO template = pc.getCharacterCode() != null ? allyCharacterMapper.selectByCode(pc.getCharacterCode()) : null;
                if (charWeaponType == null && template != null) charWeaponType = template.getWeaponType();
                if (charWeaponType != null && !charWeaponType.equals(wt.getWeaponType()))
                    throw new IllegalArgumentException("该角色职业与武器不符，仅可装备" + charWeaponType + "类武器");
            }
        }
        CharacterEquipmentPO eq = characterEquipmentMapper.selectByPlayerCharacterId(playerCharacterId);
        if (eq == null) {
            eq = new CharacterEquipmentPO();
            eq.setPlayerCharacterId(playerCharacterId);
            eq.setWeaponInstanceId(weaponInstanceId);
            eq.setArtifactHeadId(null);
            eq.setArtifactHandsId(null);
            eq.setArtifactBodyId(null);
            eq.setArtifactFeetId(null);
            characterEquipmentMapper.insert(eq);
        } else {
            eq.setWeaponInstanceId(weaponInstanceId);
            characterEquipmentMapper.update(eq);
        }
    }

    @Transactional
    public void equipArtifact(Long userId, Long playerCharacterId, String slot, Long artifactInstanceId) {
        if (userId == null || playerCharacterId == null || slot == null) return;
        if (playerCharacterMapper.selectByIdAndUserId(playerCharacterId, userId) == null) return;
        if (artifactInstanceId != null) {
            ArtifactInstancePO ai = artifactInstanceMapper.selectById(artifactInstanceId);
            if (ai == null || !userId.equals(ai.getUserId())) return;
            ArtifactTemplatePO t = artifactTemplateMapper.selectById(ai.getTemplateId());
            if (t == null || !slot.equals(t.getSlot())) return;
        }
        CharacterEquipmentPO eq = characterEquipmentMapper.selectByPlayerCharacterId(playerCharacterId);
        if (eq == null) {
            eq = new CharacterEquipmentPO();
            eq.setPlayerCharacterId(playerCharacterId);
            eq.setWeaponInstanceId(null);
            eq.setArtifactHeadId("head".equals(slot) ? artifactInstanceId : null);
            eq.setArtifactHandsId("hands".equals(slot) ? artifactInstanceId : null);
            eq.setArtifactBodyId("body".equals(slot) ? artifactInstanceId : null);
            eq.setArtifactFeetId("feet".equals(slot) ? artifactInstanceId : null);
            characterEquipmentMapper.insert(eq);
        } else {
            switch (slot) {
                case "head" -> eq.setArtifactHeadId(artifactInstanceId);
                case "hands" -> eq.setArtifactHandsId(artifactInstanceId);
                case "body" -> eq.setArtifactBodyId(artifactInstanceId);
                case "feet" -> eq.setArtifactFeetId(artifactInstanceId);
                default -> { return; }
            }
            characterEquipmentMapper.update(eq);
        }
    }

    /** 发放示例装备：1 把雨裁（固定副属性）+ 4 件救世主圣遗物（副属性随机） */
    @Transactional
    public void grantDemoEquipment(Long userId) {
        if (userId == null) return;
        WeaponTemplatePO raincutter = weaponTemplateMapper.selectByCode("weapon-raincutter");
        if (raincutter == null) return;
        WeaponInstancePO weapon = new WeaponInstancePO();
        weapon.setUserId(userId);
        weapon.setTemplateId(raincutter.getId());
        weapon.setSub1Type("attack");
        weapon.setSub1Value(30.0);
        weapon.setSub2Type("defense");
        weapon.setSub2Value(10.0);
        weapon.setSub3Type("crit_rate");
        weapon.setSub3Value(10.0);
        weapon.setSub4Type("crit_damage");
        weapon.setSub4Value(50.0);
        weaponInstanceMapper.insert(weapon);

        String[] artifactCodes = { "artifact-savior-head", "artifact-savior-hands", "artifact-savior-body", "artifact-savior-feet" };
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (String code : artifactCodes) {
            ArtifactTemplatePO t = artifactTemplateMapper.selectByCode(code);
            if (t == null) continue;
            List<String> pool = new ArrayList<>(List.of(ARTIFACT_SUB_STAT_TYPES));
            Collections.shuffle(pool);
            String t1 = pool.get(0), t2 = pool.get(1), t3 = pool.get(2), t4 = pool.get(3);
            ArtifactInstancePO ai = new ArtifactInstancePO();
            ai.setUserId(userId);
            ai.setTemplateId(t.getId());
            ai.setSub1Type(t1);
            ai.setSub1Value(randomSubValue(t1, r));
            ai.setSub2Type(t2);
            ai.setSub2Value(randomSubValue(t2, r));
            ai.setSub3Type(t3);
            ai.setSub3Value(randomSubValue(t3, r));
            ai.setSub4Type(t4);
            ai.setSub4Value(randomSubValue(t4, r));
            artifactInstanceMapper.insert(ai);
        }
    }

    private double randomSubValue(String type, ThreadLocalRandom r) {
        if ("crit_rate".equals(type) || "crit_damage".equals(type)) {
            return (double) (5 + r.nextInt(20)); // 5~24 表示 5%~24%
        }
        return (double) (5 + r.nextInt(50)); // 5~54 数值
    }
}
