package com.anime.battle.controller;

import com.anime.battle.mapper.UserChestOpenedMapper;
import com.anime.battle.service.EquipmentService;
import com.anime.battle.service.InventoryService;
import com.anime.battle.service.PlayerCharacterService;
import com.anime.battle.service.PlayerProfileService;
import com.anime.battle.service.ShopService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 当前登录用户的角色、配队与背包
 */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private static final String SESSION_USER_ID = "userId";

    private final PlayerCharacterService playerCharacterService;
    private final InventoryService inventoryService;
    private final ShopService shopService;
    private final EquipmentService equipmentService;
    private final PlayerProfileService playerProfileService;
    private final UserChestOpenedMapper userChestOpenedMapper;

    public MeController(PlayerCharacterService playerCharacterService, InventoryService inventoryService, ShopService shopService, EquipmentService equipmentService, PlayerProfileService playerProfileService, UserChestOpenedMapper userChestOpenedMapper) {
        this.playerCharacterService = playerCharacterService;
        this.inventoryService = inventoryService;
        this.shopService = shopService;
        this.equipmentService = equipmentService;
        this.playerProfileService = playerProfileService;
        this.userChestOpenedMapper = userChestOpenedMapper;
    }

    /** 获取我拥有的角色列表 */
    @GetMapping("/characters")
    public ResponseEntity<?> getMyCharacters(HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(playerCharacterService.getMyCharacters(userId));
    }

    /** 获取我的配队（4 个槽位） */
    @GetMapping("/team")
    public ResponseEntity<?> getMyTeam(HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(playerCharacterService.getMyTeam(userId));
    }

    /** 保存配队，body: { "slots": [ { "slotIndex": 1, "playerCharacterId": 1 }, ... ] }，至少 1 位最多 4 位 */
    @PutMapping("/team")
    public ResponseEntity<Map<String, String>> saveTeam(@RequestBody Map<String, List<Map<String, Object>>> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        List<Map<String, Object>> slots = body.get("slots");
        if (slots == null || slots.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "slots 不能为空"));
        }
        try {
            playerCharacterService.saveTeam(userId, slots);
            return ResponseEntity.ok(Map.of("success", "true"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /** 获取我的背包（含物品名称、描述、属性、图标、数量） */
    @GetMapping("/inventory")
    public ResponseEntity<?> getMyInventory(HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(inventoryService.getInventory(userId));
    }

    /** 使用积累经验给角色添加经验升级，body: { "amount": 数量 } */
    @PostMapping("/characters/{id}/add-exp")
    public ResponseEntity<Map<String, Object>> addCharacterExp(
            @PathVariable("id") Long characterId,
            @RequestBody Map<String, Object> body,
            HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        Object a = body.get("amount");
        int amount = a instanceof Number ? ((Number) a).intValue() : (a != null ? Integer.parseInt(a.toString()) : 0);
        if (amount <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "经验数量必须大于 0"));
        }
        try {
            Map<String, Object> result = playerCharacterService.addExpToCharacter(userId, characterId, amount);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /** 商店购买，body: { "productId": 商品id, "quantity": 购买份数 } */
    @PostMapping("/shop/purchase")
    public ResponseEntity<Map<String, Object>> shopPurchase(@RequestBody Map<String, Object> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        Object pid = body.get("productId");
        Object qty = body.get("quantity");
        int productId = pid instanceof Number ? ((Number) pid).intValue() : (pid != null ? Integer.parseInt(pid.toString()) : 0);
        int quantity = qty instanceof Number ? ((Number) qty).intValue() : (qty != null ? Integer.parseInt(qty.toString()) : 0);
        if (productId <= 0 || quantity <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "商品或数量无效"));
        }
        try {
            shopService.purchase(userId, productId, quantity);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /** 装备：获取我的武器实例列表 */
    @GetMapping("/inventory/weapons")
    public ResponseEntity<?> getMyWeapons(HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(equipmentService.getMyWeaponInstances(userId));
    }

    /** 装备：获取我的圣遗物实例列表 */
    @GetMapping("/inventory/artifacts")
    public ResponseEntity<?> getMyArtifacts(HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(equipmentService.getMyArtifactInstances(userId));
    }

    /** 装备：获取指定角色的当前装备（武器 + 四部位圣遗物） */
    @GetMapping("/characters/{id}/equipment")
    public ResponseEntity<?> getCharacterEquipment(@PathVariable("id") Long characterId, HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(equipmentService.getCharacterEquipment(userId, characterId));
    }

    /** 装备：装配/卸下武器，body: { "weaponInstanceId": Long 或 null } */
    @PutMapping("/characters/{id}/equipment/weapon")
    public ResponseEntity<Map<String, Object>> equipWeapon(@PathVariable("id") Long characterId, @RequestBody Map<String, Object> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        Object wid = body.get("weaponInstanceId");
        Long weaponInstanceId = wid == null ? null : (wid instanceof Number ? ((Number) wid).longValue() : Long.parseLong(wid.toString()));
        try {
            equipmentService.equipWeapon(userId, characterId, weaponInstanceId);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
        return ResponseEntity.ok(Map.of("success", true));
    }

    /** 装备：装配/卸下圣遗物，body: { "slot": "head|hands|body|feet", "artifactInstanceId": Long 或 null } */
    @PutMapping("/characters/{id}/equipment/artifact")
    public ResponseEntity<Map<String, Object>> equipArtifact(@PathVariable("id") Long characterId, @RequestBody Map<String, Object> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        String slot = body.get("slot") != null ? body.get("slot").toString() : null;
        Object aid = body.get("artifactInstanceId");
        Long artifactInstanceId = aid == null ? null : (aid instanceof Number ? ((Number) aid).longValue() : Long.parseLong(aid.toString()));
        if (slot == null || (!"head".equals(slot) && !"hands".equals(slot) && !"body".equals(slot) && !"feet".equals(slot))) {
            return ResponseEntity.badRequest().body(Map.of("message", "slot 必须为 head/hands/body/feet"));
        }
        equipmentService.equipArtifact(userId, characterId, slot, artifactInstanceId);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /** 装备：发放示例装备（1 武器 + 4 圣遗物），用于测试 */
    @PostMapping("/equipment/grant-demo")
    public ResponseEntity<Map<String, Object>> grantDemoEquipment(HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        equipmentService.grantDemoEquipment(userId);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /** 获取已开启的宝箱 ID 列表（地图探索用） */
    @GetMapping("/chests/opened")
    public ResponseEntity<List<String>> getOpenedChests(HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(userChestOpenedMapper.selectChestIdsByUserId(userId));
    }

    /** 开启宝箱：未开过则发摩拉+原石并记录，开过则返回已开 */
    @PostMapping("/chest/open")
    public ResponseEntity<Map<String, Object>> openChest(HttpSession session, @RequestBody Map<String, String> body) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) return ResponseEntity.status(401).build();
        String chestId = body != null ? body.get("chestId") : null;
        if (chestId == null || chestId.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "chestId required"));
        }
        if (userChestOpenedMapper.exists(userId, chestId)) {
            return ResponseEntity.ok(Map.of("alreadyOpened", true));
        }
        int mora = ThreadLocalRandom.current().nextInt(80, 251);
        int primogems = ThreadLocalRandom.current().nextInt(5, 26);
        playerProfileService.addMora(userId, mora);
        playerProfileService.addPrimogems(userId, primogems);
        userChestOpenedMapper.insert(userId, chestId);
        return ResponseEntity.ok(Map.of(
            "alreadyOpened", false,
            "mora", mora,
            "primogems", primogems
        ));
    }
}
