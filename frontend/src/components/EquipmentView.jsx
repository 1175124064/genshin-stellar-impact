import { useState, useEffect, useCallback } from 'react'
import {
  getMyCharacters,
  getMyWeapons,
  getMyArtifacts,
  getCharacterEquipment,
  equipWeapon,
  equipArtifact,
  grantDemoEquipment,
} from '../api/client'
import './EquipmentView.css'

const DEFAULT_ICON = '/mora.png'
const TAB_ARTIFACTS = 'artifacts'
const TAB_WEAPONS = 'weapons'

const STAT_LABEL = {
  attack: '攻击',
  defense: '防御',
  speed: '速度',
  hp: '生命值',
  crit_rate: '暴击率',
  crit_damage: '暴击伤害',
}
const SLOT_LABEL = { head: '头部', hands: '手部', body: '躯干', feet: '脚部' }
const QUALITY_CLASS = { 普通: 'normal', 优秀: 'fine', 精良: 'superior', 稀有: 'rare', 传奇: 'legendary' }

function formatStatValue(type, value) {
  if (value == null) return ''
  if (type === 'crit_rate' || type === 'crit_damage') return `+${value}%`
  return `+${value}`
}

function EquipmentSlot({ slotId, slotLabel, item, onDrop, onDragStart, emptyLabel }) {
  const handleDragOver = (e) => {
    e.preventDefault()
    e.currentTarget.classList.add('equip-slot--drag-over')
  }
  const handleDragLeave = (e) => e.currentTarget.classList.remove('equip-slot--drag-over')
  const handleDrop = (e) => {
    e.currentTarget.classList.remove('equip-slot--drag-over')
    e.preventDefault()
    const raw = e.dataTransfer.getData('application/json')
    if (!raw) return
    try {
      const data = JSON.parse(raw)
      onDrop(data)
    } catch (_) {}
  }

  return (
    <div
      className={`equip-slot equip-slot--${slotId} ${QUALITY_CLASS[item?.rarity] || ''}`}
      onDragOver={handleDragOver}
      onDragLeave={handleDragLeave}
      onDrop={handleDrop}
    >
      <span className="equip-slot-label">{slotLabel}</span>
      {item ? (
        <div
          className="equip-slot-item"
          draggable
          onDragStart={(e) => onDragStart(e, item, slotId)}
        >
          <img
            src={item.iconPath || DEFAULT_ICON}
            alt={item.name}
            onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_ICON }}
          />
          <span className="equip-slot-name">{item.name}</span>
          <span className="equip-slot-main">
            {STAT_LABEL[item.mainStatType] || item.mainStatType} {formatStatValue(item.mainStatType, item.mainStatValue)}
          </span>
        </div>
      ) : (
        <div className="equip-slot-empty">{emptyLabel}</div>
      )}
    </div>
  )
}

function BackpackItem({ item, type, onDragStart }) {
  const subStats = item.subStats || []
  return (
    <div
      className={`backpack-equip-item backpack-equip-item--${QUALITY_CLASS[item.rarity] || 'normal'}`}
      draggable
      onDragStart={(e) => onDragStart(e, item, type)}
    >
      <img
        className="backpack-equip-icon"
        src={item.iconPath || DEFAULT_ICON}
        alt={item.name}
        onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_ICON }}
      />
      <div className="backpack-equip-info">
        <span className="backpack-equip-name">{item.name}</span>
        <span className="backpack-equip-main">
          {STAT_LABEL[item.mainStatType] || item.mainStatType} {formatStatValue(item.mainStatType, item.mainStatValue)}
        </span>
        {item.slot != null && <span className="backpack-equip-slot">{SLOT_LABEL[item.slot]}</span>}
        {subStats.length > 0 && (
          <div className="backpack-equip-subs">
            {subStats.map((s, i) => (
              <span key={i}>{STAT_LABEL[s.type] || s.type} {formatStatValue(s.type, s.value)}</span>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}

export default function EquipmentView() {
  const [characters, setCharacters] = useState([])
  const [selectedCharId, setSelectedCharId] = useState(null)
  const [equipment, setEquipment] = useState(null)
  const [weapons, setWeapons] = useState([])
  const [artifacts, setArtifacts] = useState([])
  const [tab, setTab] = useState(TAB_WEAPONS)
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)

  const loadCharacters = useCallback(() => {
    return getMyCharacters()
      .then((list) => {
        const arr = Array.isArray(list) ? list : []
        setCharacters(arr)
        return arr
      })
      .catch(() => {
        setCharacters([])
        return []
      })
  }, [])

  const loadEquipment = useCallback(() => {
    if (!selectedCharId) return Promise.resolve()
    return getCharacterEquipment(selectedCharId).then(setEquipment).catch(() => setEquipment(null))
  }, [selectedCharId])

  const loadBackpack = useCallback(() => {
    return Promise.allSettled([
      getMyWeapons().then((w) => (Array.isArray(w) ? w : [])).catch(() => []),
      getMyArtifacts().then((a) => (Array.isArray(a) ? a : [])).catch(() => []),
    ]).then(([w, a]) => {
      setWeapons(w.status === 'fulfilled' ? w.value : [])
      setArtifacts(a.status === 'fulfilled' ? a.value : [])
    })
  }, [])

  useEffect(() => {
    setLoading(true)
    setMessage(null)
    loadCharacters().then((arr) => {
      if (arr?.length > 0) setSelectedCharId((prev) => prev == null ? arr[0].id : prev)
    })
    loadBackpack().finally(() => setLoading(false))
  }, [loadCharacters, loadBackpack])

  useEffect(() => {
    if (characters.length > 0 && selectedCharId == null) setSelectedCharId(characters[0].id)
  }, [characters, selectedCharId])

  useEffect(() => {
    loadEquipment()
  }, [loadEquipment])

  const refreshAll = () => {
    loadCharacters()
    loadBackpack()
    loadEquipment()
  }

  const handleGrantDemo = () => {
    grantDemoEquipment()
      .then(() => {
        setMessage('已发放示例装备')
        refreshAll()
      })
      .catch((e) => setMessage(e.message || '发放失败'))
  }

  const handleDropWeapon = (data) => {
    if (data.type !== 'weapon' || !selectedCharId) return
    equipWeapon(selectedCharId, data.id)
      .then(() => loadEquipment())
      .then(() => loadBackpack())
      .catch((e) => setMessage(e.message))
  }

  const handleDropArtifact = (slot) => (data) => {
    if (data.type !== 'artifact' || !selectedCharId) return
    if (data.slot && data.slot !== slot) return
    equipArtifact(selectedCharId, slot, data.id)
      .then(() => loadEquipment())
      .then(() => loadBackpack())
      .catch((e) => setMessage(e.message))
  }

  const handleUnequipWeapon = () => {
    if (!selectedCharId) return
    equipWeapon(selectedCharId, null)
      .then(() => loadEquipment())
      .then(() => loadBackpack())
      .catch((e) => setMessage(e.message))
  }

  const handleUnequipArtifact = (slot) => () => {
    if (!selectedCharId) return
    equipArtifact(selectedCharId, slot, null)
      .then(() => loadEquipment())
      .then(() => loadBackpack())
      .catch((e) => setMessage(e.message))
  }

  const onDragStart = (e, item, kind) => {
    let payload = {}
    if (kind === 'weapon') {
      payload = { type: 'weapon', id: item.id }
    } else if (kind === 'artifact') {
      payload = { type: 'artifact', id: item.id, slot: item.slot }
    } else if (kind === 'weapon-slot') {
      payload = { type: 'weapon-unequip' }
    } else if (kind?.startsWith('artifact-slot-')) {
      payload = { type: 'artifact-unequip', slot: kind.replace('artifact-slot-', '') }
    }
    e.dataTransfer.setData('application/json', JSON.stringify(payload))
    e.dataTransfer.effectAllowed = 'move'
  }

  const selectedChar = characters.find((c) => c.id === selectedCharId)
  const eq = equipment || {}

  if (loading) {
    return (
      <div className="equipment-view equipment-view--loading">
        <h2 className="equipment-title">装备</h2>
        <p className="equipment-loading">加载中…</p>
      </div>
    )
  }

  return (
    <div className="equipment-view">
      <div className="equipment-header">
        <h2 className="equipment-title">装备</h2>
        <button type="button" className="btn-sm equipment-grant-demo" onClick={handleGrantDemo}>
          领取示例装备
        </button>
      </div>
      {message && <p className="equipment-message">{message}</p>}

      <div className="equipment-layout">
        <aside className="equipment-characters">
          <p className="equipment-char-label">选择角色</p>
          {characters.map((c) => (
            <button
              key={c.id}
              type="button"
              className={`equipment-char-avatar ${selectedCharId === c.id ? 'selected' : ''}`}
              onClick={() => setSelectedCharId(c.id)}
            >
              <img
                src={c.portraitUrl || DEFAULT_ICON}
                alt={c.name}
                onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_ICON }}
              />
              <span className="equipment-char-name">{c.name}</span>
            </button>
          ))}
        </aside>

        <section className="equipment-backpack">
          <div className="equipment-tabs">
            <button type="button" className={tab === TAB_ARTIFACTS ? 'active' : ''} onClick={() => setTab(TAB_ARTIFACTS)}>圣遗物</button>
            <button type="button" className={tab === TAB_WEAPONS ? 'active' : ''} onClick={() => setTab(TAB_WEAPONS)}>武器</button>
          </div>
          <div className="equipment-backpack-list">
            {tab === TAB_ARTIFACTS && (
              <div className="backpack-equip-grid">
                {artifacts.map((a) => (
                  <BackpackItem key={a.id} item={a} type="artifact" onDragStart={onDragStart} />
                ))}
                {artifacts.length === 0 && <p className="backpack-empty">暂无圣遗物</p>}
              </div>
            )}
            {tab === TAB_WEAPONS && (
              <div className="backpack-equip-grid">
                {(selectedChar?.weaponType
                  ? weapons.filter((w) => w.weaponType === selectedChar.weaponType)
                  : weapons
                ).map((w) => (
                  <BackpackItem key={w.id} item={w} type="weapon" onDragStart={onDragStart} />
                ))}
                {weapons.length === 0 && <p className="backpack-empty">暂无武器</p>}
                {selectedChar?.weaponType && weapons.length > 0 && weapons.every((w) => w.weaponType !== selectedChar.weaponType) && (
                  <p className="backpack-empty">没有【{selectedChar.weaponType}】类武器可装备</p>
                )}
              </div>
            )}
          </div>
        </section>

        <aside className="equipment-slots-panel">
          {selectedChar ? (
            <>
              <p className="equipment-slots-title">{selectedChar.name} · 装配</p>
              {selectedChar.weaponType && (
                <p className="equipment-weapon-type-hint">仅可装备【{selectedChar.weaponType}】类武器</p>
              )}
              <EquipmentSlot
                slotId="weapon"
                slotLabel="武器"
                item={eq.weapon}
                emptyLabel="拖入武器"
                onDrop={(data) => data.type === 'weapon' && handleDropWeapon(data)}
                onDragStart={(e, item) => item && onDragStart(e, item, 'weapon-slot')}
              />
              {eq.weapon && (
                <button type="button" className="btn-sm equip-unequip" onClick={handleUnequipWeapon}>卸下武器</button>
              )}
              <EquipmentSlot
                slotId="head"
                slotLabel="头部"
                item={eq.artifactHead}
                emptyLabel="拖入头部圣遗物"
                onDrop={handleDropArtifact('head')}
                onDragStart={(e, item) => item && onDragStart(e, item, 'artifact-slot-head')}
              />
              {eq.artifactHead && <button type="button" className="btn-sm equip-unequip" onClick={handleUnequipArtifact('head')}>卸下</button>}
              <EquipmentSlot
                slotId="hands"
                slotLabel="手部"
                item={eq.artifactHands}
                emptyLabel="拖入手部圣遗物"
                onDrop={handleDropArtifact('hands')}
                onDragStart={(e, item) => item && onDragStart(e, item, 'artifact-slot-hands')}
              />
              {eq.artifactHands && <button type="button" className="btn-sm equip-unequip" onClick={handleUnequipArtifact('hands')}>卸下</button>}
              <EquipmentSlot
                slotId="body"
                slotLabel="躯干"
                item={eq.artifactBody}
                emptyLabel="拖入躯干圣遗物"
                onDrop={handleDropArtifact('body')}
                onDragStart={(e, item) => item && onDragStart(e, item, 'artifact-slot-body')}
              />
              {eq.artifactBody && <button type="button" className="btn-sm equip-unequip" onClick={handleUnequipArtifact('body')}>卸下</button>}
              <EquipmentSlot
                slotId="feet"
                slotLabel="脚部"
                item={eq.artifactFeet}
                emptyLabel="拖入脚部圣遗物"
                onDrop={handleDropArtifact('feet')}
                onDragStart={(e, item) => item && onDragStart(e, item, 'artifact-slot-feet')}
              />
              {eq.artifactFeet && <button type="button" className="btn-sm equip-unequip" onClick={handleUnequipArtifact('feet')}>卸下</button>}
            </>
          ) : (
            <p className="equipment-no-char">请先拥有角色</p>
          )}
        </aside>
      </div>
    </div>
  )
}
