-- 为已有数据库添加职业(weapon_type)列。仅需在已有库上执行一次；新建库已由 schema.sql 包含该列可跳过。
ALTER TABLE ally_character ADD COLUMN weapon_type VARCHAR(32) DEFAULT NULL AFTER element;
ALTER TABLE player_character ADD COLUMN weapon_type VARCHAR(32) DEFAULT NULL AFTER element;
ALTER TABLE monster ADD COLUMN weapon_type VARCHAR(32) DEFAULT NULL AFTER element;
ALTER TABLE weapon_template ADD COLUMN weapon_type VARCHAR(32) DEFAULT NULL AFTER name;
