package com.anime.battle.service;

import com.anime.battle.entity.ItemPO;
import com.anime.battle.entity.ShopProductPO;
import com.anime.battle.mapper.ItemMapper;
import com.anime.battle.mapper.ShopProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 商店：商品列表（含物品名称、图标）、购买（扣摩拉、加背包）
 */
@Service
public class ShopService {

    private final ShopProductMapper shopProductMapper;
    private final ItemMapper itemMapper;
    private final PlayerProfileService playerProfileService;
    private final InventoryService inventoryService;

    public ShopService(ShopProductMapper shopProductMapper, ItemMapper itemMapper,
                       PlayerProfileService playerProfileService, InventoryService inventoryService) {
        this.shopProductMapper = shopProductMapper;
        this.itemMapper = itemMapper;
        this.playerProfileService = playerProfileService;
        this.inventoryService = inventoryService;
    }

    /** 商品列表，带物品名称与图标 */
    public List<Map<String, Object>> getProducts() {
        List<ShopProductPO> list = shopProductMapper.selectAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (ShopProductPO p : list) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", p.getId());
            map.put("itemId", p.getItemId());
            map.put("quantityPerPurchase", p.getQuantityPerPurchase() != null ? p.getQuantityPerPurchase() : 1);
            map.put("priceMora", p.getPriceMora() != null ? p.getPriceMora() : 0);
            map.put("pricePrimogems", p.getPricePrimogems() != null ? p.getPricePrimogems() : 0);
            ItemPO item = p.getItemId() != null ? itemMapper.selectById(p.getItemId()) : null;
            if (item != null) {
                map.put("name", item.getName());
                map.put("iconPath", item.getIconPath());
            } else {
                map.put("name", p.getItemId());
                map.put("iconPath", null);
            }
            result.add(map);
        }
        return result;
    }

    /** 购买：批量数量；原石定价则扣原石，否则扣摩拉，并加物品到背包 */
    @Transactional
    public void purchase(Long userId, Integer productId, int quantity) {
        if (userId == null || productId == null || quantity <= 0) {
            throw new IllegalArgumentException("参数无效");
        }
        ShopProductPO product = shopProductMapper.selectById(productId);
        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        int priceMora = product.getPriceMora() != null ? product.getPriceMora() : 0;
        int pricePrimogems = product.getPricePrimogems() != null ? product.getPricePrimogems() : 0;
        int qtyPer = product.getQuantityPerPurchase() != null ? product.getQuantityPerPurchase() : 1;
        int totalItems = qtyPer * quantity;
        if (pricePrimogems > 0) {
            int totalCost = pricePrimogems * quantity;
            if (!playerProfileService.deductPrimogems(userId, totalCost)) {
                throw new IllegalArgumentException("原石不足");
            }
        } else {
            int totalCost = priceMora * quantity;
            if (totalCost <= 0) {
                throw new IllegalArgumentException("商品价格异常");
            }
            if (!playerProfileService.deductMora(userId, totalCost)) {
                throw new IllegalArgumentException("摩拉不足");
            }
        }
        inventoryService.addItem(userId, product.getItemId(), totalItems);
    }
}
