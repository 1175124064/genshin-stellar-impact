package com.anime.battle.service;

import com.anime.battle.entity.ItemPO;
import com.anime.battle.entity.PlayerInventoryPO;
import com.anime.battle.entity.StarterItemPO;
import com.anime.battle.mapper.ItemMapper;
import com.anime.battle.mapper.PlayerInventoryMapper;
import com.anime.battle.mapper.StarterItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 玩家背包：按物品堆叠，战斗结算时材料入背包
 */
@Service
public class InventoryService {

    private static final int MAX_QUANTITY_PER_STACK = 99999;

    private final PlayerInventoryMapper inventoryMapper;
    private final ItemMapper itemMapper;
    private final StarterItemMapper starterItemMapper;

    public InventoryService(PlayerInventoryMapper inventoryMapper, ItemMapper itemMapper, StarterItemMapper starterItemMapper) {
        this.inventoryMapper = inventoryMapper;
        this.itemMapper = itemMapper;
        this.starterItemMapper = starterItemMapper;
    }

    /** 开局发放物品：从 starter_item 表读取配置，用户背包中若无则发放（不写死在代码里） */
    @Transactional
    public void ensureStarterItems(Long userId) {
        if (userId == null) return;
        for (StarterItemPO row : starterItemMapper.selectAll()) {
            String itemId = row.getItemId();
            int qty = row.getQuantity() != null && row.getQuantity() > 0 ? row.getQuantity() : 1;
            if (itemId != null && inventoryMapper.selectOne(userId, itemId) == null) addItem(userId, itemId, qty);
        }
    }

    /** 增加背包中某物品数量；若物品不存在于 item 表则忽略 */
    @Transactional
    public void addItem(Long userId, String itemId, int quantity) {
        if (userId == null || itemId == null || quantity <= 0) return;
        if (itemMapper.selectById(itemId) == null) return;
        PlayerInventoryPO row = inventoryMapper.selectOne(userId, itemId);
        if (row != null) {
            int newQty = Math.min(MAX_QUANTITY_PER_STACK, (row.getQuantity() != null ? row.getQuantity() : 0) + quantity);
            inventoryMapper.updateQuantity(userId, itemId, newQty);
        } else {
            PlayerInventoryPO po = new PlayerInventoryPO();
            po.setUserId(userId);
            po.setItemId(itemId);
            po.setQuantity(Math.min(MAX_QUANTITY_PER_STACK, quantity));
            inventoryMapper.insert(po);
        }
    }

    /** 获取背包列表，带物品名称、描述、属性、图标 */
    public List<Map<String, Object>> getInventory(Long userId) {
        if (userId == null) return List.of();
        List<PlayerInventoryPO> rows = inventoryMapper.selectByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (PlayerInventoryPO r : rows) {
            ItemPO item = r.getItemId() != null ? itemMapper.selectById(r.getItemId()) : null;
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("itemId", r.getItemId());
            map.put("quantity", r.getQuantity() != null ? r.getQuantity() : 0);
            if (item != null) {
                map.put("name", item.getName());
                map.put("description", item.getDescription());
                map.put("attribute", item.getAttribute());
                map.put("iconPath", item.getIconPath());
                map.put("quality", item.getQuality());
            } else {
                map.put("name", r.getItemId());
                map.put("description", null);
                map.put("attribute", null);
                map.put("iconPath", null);
                map.put("quality", "普通");
            }
            result.add(map);
        }
        return result;
    }
}
