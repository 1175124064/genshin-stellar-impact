-- 账号等级配置：1→2需10，2→3需20，…，99→100需990（等差数列+10，上限100级）
INSERT IGNORE INTO account_level_config (level, exp_to_next)
SELECT n, 10 * n FROM (
  SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9 UNION SELECT 10
  UNION SELECT 11 UNION SELECT 12 UNION SELECT 13 UNION SELECT 14 UNION SELECT 15 UNION SELECT 16 UNION SELECT 17 UNION SELECT 18 UNION SELECT 19 UNION SELECT 20
  UNION SELECT 21 UNION SELECT 22 UNION SELECT 23 UNION SELECT 24 UNION SELECT 25 UNION SELECT 26 UNION SELECT 27 UNION SELECT 28 UNION SELECT 29 UNION SELECT 30
  UNION SELECT 31 UNION SELECT 32 UNION SELECT 33 UNION SELECT 34 UNION SELECT 35 UNION SELECT 36 UNION SELECT 37 UNION SELECT 38 UNION SELECT 39 UNION SELECT 40
  UNION SELECT 41 UNION SELECT 42 UNION SELECT 43 UNION SELECT 44 UNION SELECT 45 UNION SELECT 46 UNION SELECT 47 UNION SELECT 48 UNION SELECT 49 UNION SELECT 50
  UNION SELECT 51 UNION SELECT 52 UNION SELECT 53 UNION SELECT 54 UNION SELECT 55 UNION SELECT 56 UNION SELECT 57 UNION SELECT 58 UNION SELECT 59 UNION SELECT 60
  UNION SELECT 61 UNION SELECT 62 UNION SELECT 63 UNION SELECT 64 UNION SELECT 65 UNION SELECT 66 UNION SELECT 67 UNION SELECT 68 UNION SELECT 69 UNION SELECT 70
  UNION SELECT 71 UNION SELECT 72 UNION SELECT 73 UNION SELECT 74 UNION SELECT 75 UNION SELECT 76 UNION SELECT 77 UNION SELECT 78 UNION SELECT 79 UNION SELECT 80
  UNION SELECT 81 UNION SELECT 82 UNION SELECT 83 UNION SELECT 84 UNION SELECT 85 UNION SELECT 86 UNION SELECT 87 UNION SELECT 88 UNION SELECT 89 UNION SELECT 90
  UNION SELECT 91 UNION SELECT 92 UNION SELECT 93 UNION SELECT 94 UNION SELECT 95 UNION SELECT 96 UNION SELECT 97 UNION SELECT 98 UNION SELECT 99
) t;

-- 角色等级配置：1→2需30，2→3需80，3→4需130…（等差数列+50，上限100级）
INSERT IGNORE INTO character_level_config (level, exp_to_next)
SELECT n, 30 + (n - 1) * 50 FROM (
  SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9 UNION SELECT 10
  UNION SELECT 11 UNION SELECT 12 UNION SELECT 13 UNION SELECT 14 UNION SELECT 15 UNION SELECT 16 UNION SELECT 17 UNION SELECT 18 UNION SELECT 19 UNION SELECT 20
  UNION SELECT 21 UNION SELECT 22 UNION SELECT 23 UNION SELECT 24 UNION SELECT 25 UNION SELECT 26 UNION SELECT 27 UNION SELECT 28 UNION SELECT 29 UNION SELECT 30
  UNION SELECT 31 UNION SELECT 32 UNION SELECT 33 UNION SELECT 34 UNION SELECT 35 UNION SELECT 36 UNION SELECT 37 UNION SELECT 38 UNION SELECT 39 UNION SELECT 40
  UNION SELECT 41 UNION SELECT 42 UNION SELECT 43 UNION SELECT 44 UNION SELECT 45 UNION SELECT 46 UNION SELECT 47 UNION SELECT 48 UNION SELECT 49 UNION SELECT 50
  UNION SELECT 51 UNION SELECT 52 UNION SELECT 53 UNION SELECT 54 UNION SELECT 55 UNION SELECT 56 UNION SELECT 57 UNION SELECT 58 UNION SELECT 59 UNION SELECT 60
  UNION SELECT 61 UNION SELECT 62 UNION SELECT 63 UNION SELECT 64 UNION SELECT 65 UNION SELECT 66 UNION SELECT 67 UNION SELECT 68 UNION SELECT 69 UNION SELECT 70
  UNION SELECT 71 UNION SELECT 72 UNION SELECT 73 UNION SELECT 74 UNION SELECT 75 UNION SELECT 76 UNION SELECT 77 UNION SELECT 78 UNION SELECT 79 UNION SELECT 80
  UNION SELECT 81 UNION SELECT 82 UNION SELECT 83 UNION SELECT 84 UNION SELECT 85 UNION SELECT 86 UNION SELECT 87 UNION SELECT 88 UNION SELECT 89 UNION SELECT 90
  UNION SELECT 91 UNION SELECT 92 UNION SELECT 93 UNION SELECT 94 UNION SELECT 95 UNION SELECT 96 UNION SELECT 97 UNION SELECT 98 UNION SELECT 99
) t;

-- 初始角色（我方）- element 元素；weapon_type 职业（弓箭/单手剑/大剑/法器/长柄武器）
REPLACE INTO ally_character (id, code, name, element, weapon_type, level, current_exp, max_hp, attack, defense, speed, max_energy, portrait_url, skill_ids, passive_ids, crit_rate, crit_damage)
VALUES
(1, 'char-001', '旅行者', '风', '单手剑', 1, 0, 500, 40, 50, 100, 100, '/portraits/char-001.png', 'skill-traveler-basic,skill-traveler-skill,skill-traveler-ultimate', 'skill-traveler-passive-1,skill-traveler-passive-2', 0.3, 0.5),
(2, 'char-002', '派蒙', '物理', '法器', 1, 0, 400, 36, 40, 120, 60, '/portraits/char-002.png', 'skill-paimon-basic,skill-paimon-skill,skill-paimon-ultimate', 'skill-paimon-passive-1', 0.3, 0.5),
(3, 'char-003', '五郎', '岩', '弓箭', 1, 0, 480, 42, 52, 105, 100, '/portraits/Gacha_AvatarImg_Gorou.png', 'skill-gorou-basic,skill-gorou-skill,skill-gorou-ultimate', 'skill-gorou-passive-1', 0.3, 0.5);
UPDATE player_character SET skill_ids = 'skill-paimon-basic,skill-paimon-skill,skill-paimon-ultimate' WHERE character_code = 'char-002';
UPDATE player_character SET skill_ids = 'skill-gorou-basic,skill-gorou-skill,skill-gorou-ultimate' WHERE character_code = 'char-003';

-- 初始怪物（element 元素，weapon_type 职业可空）
REPLACE INTO monster (id, code, name, element, weapon_type, max_hp, attack, defense, speed, max_energy, exp_on_death, portrait_url, skill_ids, passive_ids, crit_rate, crit_damage)
VALUES
(1, 'enemy-001', '史莱姆', '水', NULL, 300, 60, 20, 50, 100, 20, '/portraits/enemy-001.png', 'skill-basic,skill-skill,skill-ultimate', '', 0.2, 0.5),
(2, 'enemy-002', '史莱姆王', '水', NULL, 300, 50, 25, 55, 100, 30, '/portraits/enemy-001.png', 'skill-basic,skill-skill,skill-ultimate', '', 0.2, 0.5);
UPDATE monster SET element = '水' WHERE code IN ('enemy-001', 'enemy-002');

-- 物品主数据（id 与 monster_drop.item_id 一致；品质：普通/优秀/精良/稀有/传奇）
INSERT IGNORE INTO item (id, name, description, attribute, icon_path, quality)
VALUES
('drop-slime-condensate', '史莱姆粘液', '史莱姆的粘液', '材料', '/slime_condensate.png', '普通'),
('drop-mora', '摩拉', '通用货币', '货币', '/mora.png', '普通'),
('item-intertwined-fate', '纠缠之缘', '限定祈愿道具', '材料', '/Intertwined Fate.png', '传奇');

-- 开局发放物品（新用户首次获得；在此表增删改即可，无需改代码）
INSERT IGNORE INTO starter_item (item_id, quantity)
VALUES ('item-intertwined-fate', 20);

-- 商店商品（price_mora 摩拉单价，price_primogems 原石单价，二者择一使用；在此表增删改即可）
DELETE FROM shop_product WHERE id >= 1;
INSERT INTO shop_product (id, item_id, quantity_per_purchase, price_mora, price_primogems)
VALUES
(1, 'drop-slime-condensate', 2, 10, 0),
(2, 'item-intertwined-fate', 1, 0, 160);

-- 怪物掉落（monster_id 为怪物表数字主键）
DELETE FROM monster_drop WHERE monster_id IN (1, 2);
INSERT INTO monster_drop (monster_id, item_id, item_name, quantity)
VALUES
(1, 'drop-slime-condensate', '史莱姆凝液', 2),
(1, 'drop-mora', '摩拉', 100),
(2, 'drop-slime-condensate', '史莱姆凝液', 2),
(2, 'drop-mora', '摩拉', 100);

-- 武器模板：weapon_type 职业（单手剑/大剑/法器/弓箭/长柄武器），仅同职业角色可装备
INSERT IGNORE INTO weapon_template (id, code, name, weapon_type, rarity, main_stat_type, main_stat_value, icon_path)
VALUES (1, 'weapon-raincutter', '雨裁', '单手剑', '传奇', 'attack', 100, '/equipment/weapon-raincutter.png');
UPDATE weapon_template SET weapon_type = '单手剑' WHERE code = 'weapon-raincutter';

-- 圣遗物模板：救世主套装 四部位（头/手/躯干/脚）；主属性固定，副属性随机
INSERT IGNORE INTO artifact_template (id, code, name, rarity, slot, main_stat_type, main_stat_value, icon_path)
VALUES
(1, 'artifact-savior-head', '救世主的登程风帽', '稀有', 'head', 'hp', 100, '/equipment/artifact-savior-head.png'),
(2, 'artifact-savior-hands', '救世主的执剑护手', '稀有', 'hands', 'attack', 60, '/equipment/artifact-savior-hands.png'),
(3, 'artifact-savior-body', '救世主的传承战袍', '精良', 'body', 'crit_damage', 40, '/equipment/artifact-savior-body.png'),
(4, 'artifact-savior-feet', '救世主的拓荒长靴', '优秀', 'feet', 'speed', 10, '/equipment/artifact-savior-feet.png');
