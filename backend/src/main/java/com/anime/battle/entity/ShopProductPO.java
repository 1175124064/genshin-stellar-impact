package com.anime.battle.entity;

import lombok.Data;

/**
 * 商店商品
 */
@Data
public class ShopProductPO {
    private Integer id;
    private String itemId;
    private Integer quantityPerPurchase;
    private Integer priceMora;
    private Integer pricePrimogems;
}
