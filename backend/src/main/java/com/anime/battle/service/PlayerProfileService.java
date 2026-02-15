package com.anime.battle.service;

import com.anime.battle.entity.PlayerProfilePO;
import com.anime.battle.mapper.AccountLevelConfigMapper;
import com.anime.battle.mapper.PlayerProfileMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 玩家资料：加经验、升级（账号等级）
 */
@Service
public class PlayerProfileService {

    private static final int MAX_LEVEL = 100;

    private final PlayerProfileMapper playerProfileMapper;
    private final AccountLevelConfigMapper accountLevelConfigMapper;

    public PlayerProfileService(PlayerProfileMapper playerProfileMapper,
                                AccountLevelConfigMapper accountLevelConfigMapper) {
        this.playerProfileMapper = playerProfileMapper;
        this.accountLevelConfigMapper = accountLevelConfigMapper;
    }

    /** 增加积累经验（战斗胜利获得，可在角色栏分配给角色） */
    @Transactional
    public void addStoredExp(Long userId, int amount) {
        if (userId == null || amount <= 0) return;
        playerProfileMapper.addStoredExp(userId, amount);
    }

    /** 扣除积累经验，若不足则返回 false */
    @Transactional
    public boolean consumeStoredExp(Long userId, int amount) {
        if (userId == null || amount <= 0) return true;
        PlayerProfilePO profile = playerProfileMapper.selectByUserId(userId);
        if (profile == null) return false;
        int stored = profile.getStoredExp() != null ? profile.getStoredExp() : 0;
        if (stored < amount) return false;
        profile.setStoredExp(stored - amount);
        playerProfileMapper.update(profile);
        return true;
    }

    /** 增加经验并处理升级（账号等级），上限 100 级 */
    @Transactional
    public void addExp(Long userId, int expToAdd) {
        if (userId == null || expToAdd <= 0) return;
        PlayerProfilePO profile = playerProfileMapper.selectByUserId(userId);
        if (profile == null) return;
        int level = profile.getLevel() != null ? profile.getLevel() : 1;
        int current = profile.getCurrentExp() != null ? profile.getCurrentExp() : 0;
        current += expToAdd;
        while (level < MAX_LEVEL) {
            Integer expToNext = accountLevelConfigMapper.selectExpToNext(level);
            if (expToNext == null || current < expToNext) break;
            current -= expToNext;
            level++;
        }
        if (level >= MAX_LEVEL) current = 0;
        profile.setLevel(level);
        profile.setCurrentExp(current);
        playerProfileMapper.update(profile);
    }

    /** 增加摩拉（战斗结算用） */
    @Transactional
    public void addMora(Long userId, int amount) {
        if (userId == null || amount <= 0) return;
        playerProfileMapper.addMora(userId, amount);
    }

    /** 增加原石（宝箱等） */
    @Transactional
    public void addPrimogems(Long userId, int amount) {
        if (userId == null || amount <= 0) return;
        playerProfileMapper.addDiamonds(userId, amount);
    }

    /** 扣除摩拉，不足时返回 false */
    @Transactional
    public boolean deductMora(Long userId, int amount) {
        if (userId == null || amount <= 0) return true;
        PlayerProfilePO profile = playerProfileMapper.selectByUserId(userId);
        if (profile == null) return false;
        int mora = profile.getMora() != null ? profile.getMora() : 0;
        if (mora < amount) return false;
        profile.setMora(mora - amount);
        playerProfileMapper.update(profile);
        return true;
    }

    /** 扣除原石，不足时返回 false */
    @Transactional
    public boolean deductPrimogems(Long userId, int amount) {
        if (userId == null || amount <= 0) return true;
        PlayerProfilePO profile = playerProfileMapper.selectByUserId(userId);
        if (profile == null) return false;
        int diamonds = profile.getDiamonds() != null ? profile.getDiamonds() : 0;
        if (diamonds < amount) return false;
        profile.setDiamonds(diamonds - amount);
        playerProfileMapper.update(profile);
        return true;
    }

    /** 获取升到下一级所需经验（当前等级→下一级），100 级返回 0 */
    public int getExpToNext(int level) {
        if (level >= MAX_LEVEL) return 0;
        Integer v = accountLevelConfigMapper.selectExpToNext(level);
        return v != null ? v : (10 * level);
    }
}
