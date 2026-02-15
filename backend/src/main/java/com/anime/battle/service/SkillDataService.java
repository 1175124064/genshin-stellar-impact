package com.anime.battle.service;

import com.anime.battle.entity.Skill;
import com.anime.battle.entity.Skill.EffectType;
import com.anime.battle.entity.Skill.SkillType;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 技能数据服务（内存示例，后续可接数据库）
 * 每个角色拥有：被动（可多个）、普攻、战技、终结技，跟随角色不变。
 */
@Service
public class SkillDataService {

    private final Map<String, Skill> store = new ConcurrentHashMap<>();

    public SkillDataService() {
        // 默认/通用技能（对指定敌方单体）
        put(Skill.builder().id("skill-basic").name("普攻").type(SkillType.BASIC)
                .description("对指定敌方单体造成基于角色100%攻击力的伤害").damageMultiplier(1.0).aoe(false).build());
        put(Skill.builder().id("skill-skill").name("战技").type(SkillType.SKILL)
                .description("对指定敌方单体造成基于角色150%攻击力的伤害").damageMultiplier(1.5).aoe(false).build());
        put(Skill.builder().id("skill-ultimate").name("终结技").type(SkillType.ULTIMATE)
                .description("对指定敌方单体造成基于角色200%攻击力的伤害").damageMultiplier(2.0).aoe(false).build());

        // 旅行者：普攻、战技（重拳出击 200%）、终结技（必定暴击）
        put(Skill.builder().id("skill-traveler-basic").name("普攻").type(SkillType.BASIC).damageMultiplier(1.0).aoe(false).build());
        put(Skill.builder().id("skill-traveler-skill").name("重拳出击").type(SkillType.SKILL).description("造成攻击力200%的伤害").damageMultiplier(2.0).aoe(false).build());
        put(Skill.builder().id("skill-traveler-ultimate").name("必定暴击").type(SkillType.ULTIMATE).description("必定暴击").damageMultiplier(2.0).aoe(true).effectType(EffectType.FORCE_CRIT).build());

        // 旅行者被动
        put(Skill.builder().id("skill-traveler-passive-1").name("提瓦特之星").type(SkillType.PASSIVE)
                .description("编队所有角色进入战斗时攻击力提升100%").damageMultiplier(0).aoe(false)
                .effectType(EffectType.BUFF_ATK_PCT).effectValue(100.0).build());
        put(Skill.builder().id("skill-traveler-passive-2").name("提瓦特之空").type(SkillType.PASSIVE)
                .description("编队所有角色进入战斗时防御力提升100%").damageMultiplier(0).aoe(false)
                .effectType(EffectType.BUFF_DEF_PCT).effectValue(100.0).build());

        // 五郎：被动 + 呲牙裂扇箭 / 犬坂吠吠方圆阵 / 兽牙逐突形胜战法
        put(Skill.builder().id("skill-gorou-passive-1").name("不畏风雨").type(SkillType.PASSIVE)
                .description("开局额外回复30点能量").damageMultiplier(0).aoe(false)
                .effectType(EffectType.START_ENERGY).effectValue(30.0).build());
        put(Skill.builder().id("skill-gorou-basic").name("呲牙裂扇箭").type(SkillType.BASIC)
                .description("进行三段(50%)或四段(50%)的连续弓箭射击，每段基于角色攻击力30%的伤害")
                .damageMultiplier(0).aoe(false)
                .hitCountMin(3).hitCountMax(4).multiplierPerHit(0.3).build());
        put(Skill.builder().id("skill-gorou-skill").name("犬坂吠吠方圆阵").type(SkillType.SKILL)
                .description("对指定敌方单体造成基于角色180%攻击力的伤害").damageMultiplier(1.8).aoe(false).build());
        put(Skill.builder().id("skill-gorou-ultimate").name("兽牙逐突形胜战法").type(SkillType.ULTIMATE)
                .description("对指定敌方单体造成基于角色300%攻击力的伤害").damageMultiplier(3.0).aoe(false).build());

        // 派蒙：被动 + 派蒙出击 / 派蒙冲击 / 派蒙冲刺
        put(Skill.builder().id("skill-paimon-passive-1").name("乌拉呀哈").type(SkillType.PASSIVE)
                .description("开局额外回复30点能量").damageMultiplier(0).aoe(false)
                .effectType(EffectType.START_ENERGY).effectValue(30.0).build());
        put(Skill.builder().id("skill-paimon-basic").name("派蒙出击").type(SkillType.BASIC)
                .description("对指定敌方单体造成基于角色100%攻击力的伤害").damageMultiplier(1.0).aoe(false).build());
        put(Skill.builder().id("skill-paimon-skill").name("派蒙冲击").type(SkillType.SKILL)
                .description("对指定敌方单体造成基于角色150%攻击力的伤害").damageMultiplier(1.5).aoe(false).build());
        put(Skill.builder().id("skill-paimon-ultimate").name("派蒙冲刺").type(SkillType.ULTIMATE)
                .description("对指定敌方单体造成基于角色200%攻击力的伤害").damageMultiplier(2.0).aoe(false).build());
    }

    private void put(Skill s) {
        store.put(s.getId(), s);
    }

    public Skill getById(String id) {
        return store.get(id);
    }

    public List<Skill> listAll() {
        return List.copyOf(store.values());
    }
}
