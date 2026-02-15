package com.anime.battle.controller;

import com.anime.battle.entity.PlayerProfilePO;
import com.anime.battle.entity.UserPO;
import com.anime.battle.service.AuthService;
import com.anime.battle.service.InventoryService;
import com.anime.battle.service.PlayerCharacterService;
import com.anime.battle.service.PlayerProfileService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 注册 / 登录 / 登出 / 当前用户
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String SESSION_USER_ID = "userId";

    private final AuthService authService;
    private final PlayerProfileService playerProfileService;
    private final PlayerCharacterService playerCharacterService;
    private final InventoryService inventoryService;

    public AuthController(AuthService authService, PlayerProfileService playerProfileService,
                          PlayerCharacterService playerCharacterService, InventoryService inventoryService) {
        this.authService = authService;
        this.playerProfileService = playerProfileService;
        this.playerCharacterService = playerCharacterService;
        this.inventoryService = inventoryService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> body, HttpSession session) {
        String username = body.get("username");
        String password = body.get("password");
        try {
            authService.register(username, password);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "注册成功，请登录"));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body, HttpSession session) {
        String username = body.get("username");
        String password = body.get("password");
        UserPO user = authService.login(username, password);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "用户名或密码错误"));
        }
        session.setAttribute(SESSION_USER_ID, user.getId());
        PlayerProfilePO profile = authService.getOrCreateProfile(user.getId());
        playerCharacterService.ensureUserHasStarterCharacters(user.getId());
        inventoryService.ensureStarterItems(user.getId());
        int level = profile.getLevel() != null ? profile.getLevel() : 1;
        int currentExp = profile.getCurrentExp() != null ? profile.getCurrentExp() : 0;
        int expToNext = playerProfileService.getExpToNext(level);
        int storedExp = profile.getStoredExp() != null ? profile.getStoredExp() : 0;
        return ResponseEntity.ok(Map.of(
                "success", true,
                "user", Map.of(
                        "id", user.getId(),
                        "username", user.getUsername(),
                        "level", level,
                        "currentExp", currentExp,
                        "expToNext", expToNext,
                        "mora", profile.getMora() != null ? profile.getMora() : 0,
                        "primogems", profile.getDiamonds() != null ? profile.getDiamonds() : 0,
                        "storedExp", storedExp
                )
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("loggedIn", false));
        }
        UserPO user = authService.getById(userId);
        if (user == null) {
            session.removeAttribute(SESSION_USER_ID);
            return ResponseEntity.status(401).body(Map.of("loggedIn", false));
        }
        PlayerProfilePO profile = authService.getOrCreateProfile(userId);
        playerCharacterService.ensureUserHasStarterCharacters(userId);
        inventoryService.ensureStarterItems(userId);
        int level = profile.getLevel() != null ? profile.getLevel() : 1;
        int currentExp = profile.getCurrentExp() != null ? profile.getCurrentExp() : 0;
        int expToNext = playerProfileService.getExpToNext(level);
        int storedExp = profile.getStoredExp() != null ? profile.getStoredExp() : 0;
        return ResponseEntity.ok(Map.of(
                "loggedIn", true,
                "user", Map.of(
                        "id", user.getId(),
                        "username", user.getUsername(),
                        "level", level,
                        "currentExp", currentExp,
                        "expToNext", expToNext,
                        "mora", profile.getMora() != null ? profile.getMora() : 0,
                        "primogems", profile.getDiamonds() != null ? profile.getDiamonds() : 0,
                        "storedExp", storedExp
                )
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("success", true));
    }
}
