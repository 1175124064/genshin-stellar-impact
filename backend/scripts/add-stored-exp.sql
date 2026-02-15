-- 为已有数据库添加「积累经验」字段（只需执行一次）
-- 使用方式：mysql -u 用户名 -p 数据库名 < scripts/add-stored-exp.sql
-- 或在 MySQL 客户端、Navicat 等工具中执行下面这一行：

ALTER TABLE player_profile ADD COLUMN stored_exp INT NOT NULL DEFAULT 0 AFTER diamonds;
