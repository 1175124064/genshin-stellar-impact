-- 开局发放物品表（配置化，不写死在代码里）。仅需在已有库上执行一次。
CREATE TABLE IF NOT EXISTS starter_item (
    item_id VARCHAR(64) PRIMARY KEY,
    quantity INT NOT NULL DEFAULT 1,
    FOREIGN KEY (item_id) REFERENCES item(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
INSERT IGNORE INTO starter_item (item_id, quantity) VALUES ('item-intertwined-fate', 20);
