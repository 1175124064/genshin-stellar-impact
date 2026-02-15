package com.anime.battle.service;

import com.anime.battle.entity.PlayerProfilePO;
import com.anime.battle.entity.UserPO;
import com.anime.battle.mapper.PlayerProfileMapper;
import com.anime.battle.mapper.UserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 注册/登录：用户写入 MySQL，密码 BCrypt 加密；注册时创建玩家资料（等级/摩拉/钻石）
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PlayerProfileMapper playerProfileMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserMapper userMapper, PlayerProfileMapper playerProfileMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.playerProfileMapper = playerProfileMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(String username, String password) {
        if (username == null || username.isBlank()) throw new IllegalArgumentException("用户名不能为空");
        if (password == null || password.length() < 6) throw new IllegalArgumentException("密码至少 6 位");
        if (userMapper.selectByUsername(username.trim()) != null) throw new IllegalArgumentException("用户名已存在");
        UserPO po = new UserPO();
        po.setUsername(username.trim());
        po.setPassword(passwordEncoder.encode(password));
        userMapper.insert(po);
        PlayerProfilePO profile = new PlayerProfilePO();
        profile.setUserId(po.getId());
        profile.setLevel(1);
        profile.setCurrentExp(0);
        profile.setMora(0);
        profile.setDiamonds(0);
        profile.setStoredExp(0);
        playerProfileMapper.insert(profile);
    }

    public UserPO login(String username, String password) {
        if (username == null || password == null) return null;
        UserPO user = userMapper.selectByUsername(username.trim());
        if (user == null) return null;
        if (!passwordEncoder.matches(password, user.getPassword())) return null;
        return user;
    }

    public UserPO getById(Long id) {
        return id == null ? null : userMapper.selectById(id);
    }

    /** 获取玩家资料，若不存在则创建默认并返回 */
    public PlayerProfilePO getOrCreateProfile(Long userId) {
        if (userId == null) return null;
        PlayerProfilePO p = playerProfileMapper.selectByUserId(userId);
        if (p != null) return p;
        PlayerProfilePO newProfile = new PlayerProfilePO();
        newProfile.setUserId(userId);
        newProfile.setLevel(1);
        newProfile.setCurrentExp(0);
        newProfile.setMora(0);
        newProfile.setDiamonds(0);
        newProfile.setStoredExp(0);
        playerProfileMapper.insert(newProfile);
        return newProfile;
    }
}
