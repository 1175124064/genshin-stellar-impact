-- 确保库与连接使用 UTF-8（避免中文乱码）
SET NAMES utf8mb4;
ALTER DATABASE anime_battle CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 重建含中文的表，清除乱码（保留 user 表不动）
DROP TABLE IF EXISTS user_chest_opened;
DROP TABLE IF EXISTS character_equipment;
DROP TABLE IF EXISTS weapon_instance;
DROP TABLE IF EXISTS artifact_instance;
DROP TABLE IF EXISTS weapon_template;
DROP TABLE IF EXISTS artifact_template;
DROP TABLE IF EXISTS shop_product;
DROP TABLE IF EXISTS starter_item;
DROP TABLE IF EXISTS player_inventory;
DROP TABLE IF EXISTS item;
DROP TABLE IF EXISTS monster_drop;
DROP TABLE IF EXISTS monster;
DROP TABLE IF EXISTS player_team_slot;
DROP TABLE IF EXISTS player_character;
DROP TABLE IF EXISTS ally_character;

-- 用户表（账号注册/登录）
CREATE TABLE IF NOT EXISTS `user` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(128) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家资料（等级、当前经验、摩拉、原石、积累经验，按账号区分；战斗经验进入积累经验，可在角色栏分配给角色升级）
CREATE TABLE IF NOT EXISTS player_profile (
    user_id BIGINT PRIMARY KEY,
    level INT NOT NULL DEFAULT 1,
    current_exp INT NOT NULL DEFAULT 0,
    mora INT NOT NULL DEFAULT 0,
    diamonds INT NOT NULL DEFAULT 0,
    stored_exp INT NOT NULL DEFAULT 0,
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 账号等级配置：每级升到下一级所需经验，等差数列 10+10*(level-1)，上限100级
CREATE TABLE IF NOT EXISTS account_level_config (
    level INT PRIMARY KEY,
    exp_to_next INT NOT NULL
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 角色等级配置：每级升到下一级所需经验，等差数列 30+50*(level-1)，上限100级
CREATE TABLE IF NOT EXISTS character_level_config (
    level INT PRIMARY KEY,
    exp_to_next INT NOT NULL
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 角色表（我方角色，数字主键，code 为业务编号如 char-001；max_energy 为终结技所需能量上限）
CREATE TABLE IF NOT EXISTS ally_character (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    element VARCHAR(50),
    weapon_type VARCHAR(32),
    level INT NOT NULL DEFAULT 1,
    current_exp INT NOT NULL DEFAULT 0,
    max_hp INT NOT NULL,
    attack INT NOT NULL,
    defense INT NOT NULL,
    speed INT NOT NULL,
    max_energy INT NOT NULL DEFAULT 100,
    portrait_url VARCHAR(255),
    skill_ids VARCHAR(255),
    passive_ids VARCHAR(255),
    crit_rate DOUBLE DEFAULT 0.3,
    crit_damage DOUBLE DEFAULT 0.5
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家拥有角色（每个账号一份，含等级、攻击等；character_code 对应 ally_character.code 模板）
CREATE TABLE IF NOT EXISTS player_character (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    character_code VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    element VARCHAR(50),
    weapon_type VARCHAR(32),
    level INT NOT NULL DEFAULT 1,
    current_exp INT NOT NULL DEFAULT 0,
    max_hp INT NOT NULL,
    attack INT NOT NULL,
    defense INT NOT NULL,
    speed INT NOT NULL,
    portrait_url VARCHAR(255),
    skill_ids VARCHAR(255),
    crit_rate DOUBLE DEFAULT 0.3,
    crit_damage DOUBLE DEFAULT 0.5,
    UNIQUE KEY uk_user_character (user_id, character_code),
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家配队槽位（1-4 位，每槽一个 player_character.id；至少 1 位最多 4 位由业务校验）
CREATE TABLE IF NOT EXISTS player_team_slot (
    user_id BIGINT NOT NULL,
    slot_index TINYINT NOT NULL,
    player_character_id BIGINT NULL,
    PRIMARY KEY (user_id, slot_index),
    CHECK (slot_index >= 1 AND slot_index <= 4),
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE,
    FOREIGN KEY (player_character_id) REFERENCES player_character(id) ON DELETE SET NULL
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 怪物表（数字主键，code 为业务编号如 enemy-001；max_energy 为终结技所需能量上限）
CREATE TABLE IF NOT EXISTS monster (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    element VARCHAR(50),
    weapon_type VARCHAR(32),
    max_hp INT NOT NULL,
    attack INT NOT NULL,
    defense INT NOT NULL,
    speed INT NOT NULL,
    max_energy INT NOT NULL DEFAULT 100,
    exp_on_death INT NOT NULL DEFAULT 0,
    portrait_url VARCHAR(255),
    skill_ids VARCHAR(255),
    passive_ids VARCHAR(255),
    crit_rate DOUBLE DEFAULT 0.3,
    crit_damage DOUBLE DEFAULT 0.5
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 怪物掉落表（monster_id 引用怪物表数字主键）
CREATE TABLE IF NOT EXISTS monster_drop (
    id BIGINT AUTO_INCREMENT,
    monster_id BIGINT NOT NULL,
    item_id VARCHAR(64) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_monster_item (monster_id, item_id),
    FOREIGN KEY (monster_id) REFERENCES monster(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 物品主数据（id 与 monster_drop.item_id 对应；描述、属性、图标、品质）
CREATE TABLE IF NOT EXISTS item (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    attribute VARCHAR(64),
    icon_path VARCHAR(255),
    quality VARCHAR(32) NOT NULL DEFAULT '普通'
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 商店商品（每行：出售物品、每份数量、单价摩拉）
DROP TABLE IF EXISTS shop_product;
CREATE TABLE IF NOT EXISTS shop_product (
    id INT AUTO_INCREMENT PRIMARY KEY,
    item_id VARCHAR(64) NOT NULL,
    quantity_per_purchase INT NOT NULL DEFAULT 1,
    price_mora INT NOT NULL DEFAULT 0,
    price_primogems INT NOT NULL DEFAULT 0,
    FOREIGN KEY (item_id) REFERENCES item(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 开局发放物品（新用户首次获得；仅配置 item_id 与数量，不写死在代码里）
CREATE TABLE IF NOT EXISTS starter_item (
    item_id VARCHAR(64) PRIMARY KEY,
    quantity INT NOT NULL DEFAULT 1,
    FOREIGN KEY (item_id) REFERENCES item(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家背包：每个账号一份，按物品堆叠数量
CREATE TABLE IF NOT EXISTS player_inventory (
    user_id BIGINT NOT NULL,
    item_id VARCHAR(64) NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id, item_id),
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE,
    FOREIGN KEY (item_id) REFERENCES item(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 武器模板（主属性固定；副属性在实例生成时随机）
CREATE TABLE IF NOT EXISTS weapon_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    weapon_type VARCHAR(32),
    rarity VARCHAR(32) NOT NULL DEFAULT '普通',
    main_stat_type VARCHAR(32) NOT NULL,
    main_stat_value DOUBLE NOT NULL DEFAULT 0,
    icon_path VARCHAR(255)
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 圣遗物模板（部位：head/hands/body/feet；主属性固定，副属性随机）
CREATE TABLE IF NOT EXISTS artifact_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    rarity VARCHAR(32) NOT NULL DEFAULT '普通',
    slot VARCHAR(32) NOT NULL,
    main_stat_type VARCHAR(32) NOT NULL,
    main_stat_value DOUBLE NOT NULL DEFAULT 0,
    icon_path VARCHAR(255)
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家拥有的武器实例（每个实例 4 条随机副属性）
CREATE TABLE IF NOT EXISTS weapon_instance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    template_id BIGINT NOT NULL,
    sub_1_type VARCHAR(32), sub_1_value DOUBLE,
    sub_2_type VARCHAR(32), sub_2_value DOUBLE,
    sub_3_type VARCHAR(32), sub_3_value DOUBLE,
    sub_4_type VARCHAR(32), sub_4_value DOUBLE,
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE,
    FOREIGN KEY (template_id) REFERENCES weapon_template(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家拥有的圣遗物实例
CREATE TABLE IF NOT EXISTS artifact_instance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    template_id BIGINT NOT NULL,
    sub_1_type VARCHAR(32), sub_1_value DOUBLE,
    sub_2_type VARCHAR(32), sub_2_value DOUBLE,
    sub_3_type VARCHAR(32), sub_3_value DOUBLE,
    sub_4_type VARCHAR(32), sub_4_value DOUBLE,
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE,
    FOREIGN KEY (template_id) REFERENCES artifact_template(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家已开启的宝箱（地图探索用，每个宝箱每人只能开一次）
CREATE TABLE IF NOT EXISTS user_chest_opened (
    user_id BIGINT NOT NULL,
    chest_id VARCHAR(64) NOT NULL,
    PRIMARY KEY (user_id, chest_id),
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 角色装备（每个玩家角色一行；未装备为 NULL）
CREATE TABLE IF NOT EXISTS character_equipment (
    player_character_id BIGINT PRIMARY KEY,
    weapon_instance_id BIGINT NULL,
    artifact_head_id BIGINT NULL,
    artifact_hands_id BIGINT NULL,
    artifact_body_id BIGINT NULL,
    artifact_feet_id BIGINT NULL,
    FOREIGN KEY (player_character_id) REFERENCES player_character(id) ON DELETE CASCADE,
    FOREIGN KEY (weapon_instance_id) REFERENCES weapon_instance(id) ON DELETE SET NULL,
    FOREIGN KEY (artifact_head_id) REFERENCES artifact_instance(id) ON DELETE SET NULL,
    FOREIGN KEY (artifact_hands_id) REFERENCES artifact_instance(id) ON DELETE SET NULL,
    FOREIGN KEY (artifact_body_id) REFERENCES artifact_instance(id) ON DELETE SET NULL,
    FOREIGN KEY (artifact_feet_id) REFERENCES artifact_instance(id) ON DELETE SET NULL
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 已有库升级（Spring 执行 schema.sql 时不支持 DELIMITER/存储过程，需在 MySQL 客户端手动执行一次）：
-- ALTER TABLE player_profile ADD COLUMN current_exp INT NOT NULL DEFAULT 0 AFTER level;
-- ALTER TABLE item ADD COLUMN quality VARCHAR(32) NOT NULL DEFAULT '普通' AFTER icon_path;
-- ALTER TABLE player_profile ADD COLUMN stored_exp INT NOT NULL DEFAULT 0 AFTER diamonds;
-- ALTER TABLE ally_character ADD COLUMN max_energy INT NOT NULL DEFAULT 100 AFTER speed;
-- ALTER TABLE monster ADD COLUMN max_energy INT NOT NULL DEFAULT 100 AFTER speed;
-- ALTER TABLE ally_character ADD COLUMN passive_ids VARCHAR(255) AFTER skill_ids;
-- ALTER TABLE monster ADD COLUMN passive_ids VARCHAR(255) AFTER skill_ids;
