const BASE = '/api'

const defaultFetchOpts = { credentials: 'include' }

export async function authMe() {
  const res = await fetch(`${BASE}/auth/me`, defaultFetchOpts)
  const data = await res.json().catch(() => ({}))
  if (res.status === 401) return { loggedIn: false }
  return data
}

export async function authRegister(username, password) {
  const res = await fetch(`${BASE}/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ username, password }),
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || '注册失败')
  return data
}

export async function authLogin(username, password) {
  const res = await fetch(`${BASE}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ username, password }),
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || '登录失败')
  return data
}

export async function authLogout() {
  await fetch(`${BASE}/auth/logout`, { method: 'POST', ...defaultFetchOpts })
}

export async function getCharacters() {
  const res = await fetch(`${BASE}/characters`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取角色失败')
  return res.json()
}

/** 我拥有的角色列表（含等级、攻击等） */
export async function getMyCharacters() {
  const res = await fetch(`${BASE}/me/characters`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取我的角色失败')
  return res.json()
}

/** 我的配队（4 个槽位） */
export async function getMyTeam() {
  const res = await fetch(`${BASE}/me/team`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取配队失败')
  return res.json()
}

/** 保存配队，slots: [{ slotIndex, playerCharacterId }, ...]，至少 1 位最多 4 位 */
export async function saveTeam(slots) {
  const res = await fetch(`${BASE}/me/team`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ slots }),
  })
  if (!res.ok) {
    const data = await res.json().catch(() => ({}))
    throw new Error(data.message || '保存配队失败')
  }
  return res.json()
}

export async function getSkills() {
  const res = await fetch(`${BASE}/skills`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取技能失败')
  return res.json()
}

/** 创建战斗：allyIds 为玩家角色 id 数组（数字），enemyIds 为怪物 code 数组 */
export async function createBattle(allyIds, enemyIds) {
  const res = await fetch(`${BASE}/battle/create`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ allyIds, enemyIds }),
  })
  if (!res.ok) throw new Error('创建战斗失败')
  return res.json()
}

export async function getBattle(sessionId) {
  const res = await fetch(`${BASE}/battle/${sessionId}`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取战斗状态失败')
  return res.json()
}

export async function executeAction(sessionId, actorId, skillId, targetId) {
  const res = await fetch(`${BASE}/battle/action`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ sessionId, actorId, skillId, targetId }),
  })
  if (!res.ok) {
    const err = await res.json().catch(() => ({}))
    throw new Error(err.message || '执行行动失败')
  }
  return res.json()
}

/** 使用积累战斗经验给角色添加经验升级 */
export async function addCharacterExp(characterId, amount) {
  const res = await fetch(`${BASE}/me/characters/${characterId}/add-exp`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ amount }),
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || '添加经验失败')
  return data
}

/** 商店商品列表 */
export async function getShopProducts() {
  const res = await fetch(`${BASE}/shop/products`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取商品失败')
  return res.json()
}

/** 商店购买，quantity 为购买份数（可批量） */
export async function shopPurchase(productId, quantity) {
  const res = await fetch(`${BASE}/me/shop/purchase`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ productId, quantity }),
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || '购买失败')
  return data
}

/** 我的背包（含物品 name, description, attribute, iconPath, quantity） */
export async function getMyInventory() {
  const res = await fetch(`${BASE}/me/inventory`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取背包失败')
  return res.json()
}

/** 装备：我的武器实例列表 */
export async function getMyWeapons() {
  const res = await fetch(`${BASE}/me/inventory/weapons`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取武器列表失败')
  return res.json()
}

/** 装备：我的圣遗物实例列表 */
export async function getMyArtifacts() {
  const res = await fetch(`${BASE}/me/inventory/artifacts`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取圣遗物列表失败')
  return res.json()
}

/** 装备：指定角色的当前装备（武器 + 四部位圣遗物） */
export async function getCharacterEquipment(characterId) {
  const res = await fetch(`${BASE}/me/characters/${characterId}/equipment`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取角色装备失败')
  return res.json()
}

/** 装备：装配/卸下武器 */
export async function equipWeapon(characterId, weaponInstanceId) {
  const res = await fetch(`${BASE}/me/characters/${characterId}/equipment/weapon`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ weaponInstanceId }),
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || '装配失败')
  return data
}

/** 装备：装配/卸下圣遗物，slot: head|hands|body|feet */
export async function equipArtifact(characterId, slot, artifactInstanceId) {
  const res = await fetch(`${BASE}/me/characters/${characterId}/equipment/artifact`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ slot, artifactInstanceId }),
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || '装配失败')
  return data
}

/** 装备：发放示例装备（1 武器 + 4 圣遗物） */
export async function grantDemoEquipment() {
  const res = await fetch(`${BASE}/me/equipment/grant-demo`, {
    method: 'POST',
    credentials: 'include',
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.message || '发放失败')
  return data
}

/** 若当前是敌方回合则自动执行敌方行动直到轮到我方或战斗结束 */
export async function runEnemyTurn(sessionId) {
  const res = await fetch(`${BASE}/run-enemy-turn`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ sessionId }),
  })
  if (!res.ok) throw new Error('敌方回合执行失败')
  return res.json()
}

/** 已开启的宝箱 ID 列表（地图探索用） */
export async function getOpenedChests() {
  const res = await fetch(`${BASE}/me/chests/opened`, defaultFetchOpts)
  if (!res.ok) throw new Error('获取已开宝箱失败')
  return res.json()
}

/** 开启宝箱，返回 { alreadyOpened, mora?, primogems? } */
export async function openChest(chestId) {
  const res = await fetch(`${BASE}/me/chest/open`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({ chestId }),
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.error || '开启宝箱失败')
  return data
}
