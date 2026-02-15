-- 商店商品支持原石定价。仅需在已有库上执行一次。
ALTER TABLE shop_product ADD COLUMN price_primogems INT NOT NULL DEFAULT 0 AFTER price_mora;
