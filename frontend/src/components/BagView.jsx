import { useState, useEffect, useCallback } from 'react'
import { getMyInventory, getMyWeapons, getMyArtifacts } from '../api/client'
import './BagView.css'

const BAG_SLOTS = 40
const DEFAULT_ICON = '/mora.png'
const TAB_ITEMS = 'items'
const TAB_ARTIFACTS = 'artifacts'
const TAB_WEAPONS = 'weapons'

const QUALITY_CLASS = {
  普通: 'normal',
  优秀: 'fine',
  精良: 'superior',
  稀有: 'rare',
  传奇: 'legendary',
}
const STAT_LABEL = {
  attack: '攻击',
  defense: '防御',
  speed: '速度',
  hp: '生命值',
  crit_rate: '暴击率',
  crit_damage: '暴击伤害',
}
const SLOT_LABEL = { head: '头部', hands: '手部', body: '躯干', feet: '脚部' }

function getQualityClass(quality) {
  return QUALITY_CLASS[quality] || 'normal'
}

function formatStatValue(type, value) {
  if (value == null) return ''
  if (type === 'crit_rate' || type === 'crit_damage') return `+${value}%`
  return `+${value}`
}

function BagEquipSlot({ item, slotLabel }) {
  const subStats = item.subStats || []
  const qClass = getQualityClass(item.rarity)
  const mainText = `${STAT_LABEL[item.mainStatType] || item.mainStatType} ${formatStatValue(item.mainStatType, item.mainStatValue)}`
  return (
    <div className={`bag-slot ${qClass ? `bag-slot--${qClass}` : ''}`}>
      <div className="bag-slot-item">
        <img
          className="bag-slot-icon"
          src={item.iconPath || DEFAULT_ICON}
          alt={item.name}
          onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_ICON }}
        />
        <div className={`bag-slot-tooltip ${qClass ? `bag-slot-tooltip--${qClass}` : ''}`} role="tooltip">
          <div className="bag-tooltip-name">{item.name}</div>
          <div className="bag-tooltip-attr">{item.rarity} {slotLabel != null ? ` · ${slotLabel}` : ''}</div>
          <div className="bag-tooltip-desc">{mainText}</div>
          {subStats.length > 0 && (
            <div className="bag-tooltip-subs">
              {subStats.map((s, i) => (
                <span key={i}>{STAT_LABEL[s.type] || s.type} {formatStatValue(s.type, s.value)}</span>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}

export default function BagView() {
  const [tab, setTab] = useState(TAB_ITEMS)
  const [materials, setMaterials] = useState([])
  const [weapons, setWeapons] = useState([])
  const [artifacts, setArtifacts] = useState([])
  const [loading, setLoading] = useState(true)

  const loadAll = useCallback(() => {
    setLoading(true)
    Promise.allSettled([
      getMyInventory().then((d) => (Array.isArray(d) ? d : [])).catch(() => []),
      getMyWeapons().then((d) => (Array.isArray(d) ? d : [])).catch(() => []),
      getMyArtifacts().then((d) => (Array.isArray(d) ? d : [])).catch(() => []),
    ]).then(([m, w, a]) => {
      setMaterials(m.status === 'fulfilled' ? m.value : [])
      setWeapons(w.status === 'fulfilled' ? w.value : [])
      setArtifacts(a.status === 'fulfilled' ? a.value : [])
    })
    .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    loadAll()
  }, [loadAll])

  const slots = []
  for (let i = 0; i < materials.length && slots.length < BAG_SLOTS; i++) {
    slots.push({ type: 'item', ...materials[i] })
  }
  while (slots.length < BAG_SLOTS) {
    slots.push({ type: 'empty' })
  }

  if (loading) {
    return (
      <div className="bag-view">
        <h2 className="bag-title">背包</h2>
        <p className="bag-loading">加载中…</p>
      </div>
    )
  }

  return (
    <div className="bag-view">
      <h2 className="bag-title">背包</h2>
      <p className="bag-hint">战斗获得的材料会放入背包；摩拉已结算到账户。装备可在「装备」页装配到角色。</p>

      <div className="bag-tabs">
        <button type="button" className={tab === TAB_ITEMS ? 'active' : ''} onClick={() => setTab(TAB_ITEMS)}>材料</button>
        <button type="button" className={tab === TAB_ARTIFACTS ? 'active' : ''} onClick={() => setTab(TAB_ARTIFACTS)}>圣遗物</button>
        <button type="button" className={tab === TAB_WEAPONS ? 'active' : ''} onClick={() => setTab(TAB_WEAPONS)}>武器</button>
      </div>

      <div className="bag-content">
        {tab === TAB_ITEMS && (
          <div className="bag-grid">
            {slots.map((slot, i) => {
              const qClass = slot.type === 'item' ? getQualityClass(slot.quality) : ''
              return (
                <div
                  key={slot.itemId ? slot.itemId + i : i}
                  className={`bag-slot ${qClass ? `bag-slot--${qClass}` : ''}`}
                >
                  {slot.type === 'item' ? (
                    <div className="bag-slot-item">
                      <img
                        className="bag-slot-icon"
                        src={slot.iconPath || DEFAULT_ICON}
                        alt={slot.name}
                        onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_ICON }}
                      />
                      <span className="bag-slot-qty">{slot.quantity}</span>
                      <div className={`bag-slot-tooltip ${qClass ? `bag-slot-tooltip--${qClass}` : ''}`} role="tooltip">
                        <div className="bag-tooltip-name">{slot.name}</div>
                        {slot.description && <div className="bag-tooltip-desc">{slot.description}</div>}
                        {slot.attribute && <div className="bag-tooltip-attr">属性：{slot.attribute}</div>}
                      </div>
                    </div>
                  ) : (
                    <span className="bag-slot-empty" />
                  )}
                </div>
              )
            })}
          </div>
        )}

        {tab === TAB_ARTIFACTS && (
          <div className="bag-grid">
            {artifacts.length === 0 ? (
              <p className="bag-empty bag-empty-full">暂无圣遗物</p>
            ) : (
              <>
                {artifacts.map((a) => (
                  <BagEquipSlot key={a.id} item={a} slotLabel={SLOT_LABEL[a.slot]} />
                ))}
                {Array.from({ length: Math.max(0, BAG_SLOTS - artifacts.length) }).map((_, i) => (
                  <div key={`e-${i}`} className="bag-slot">
                    <span className="bag-slot-empty" />
                  </div>
                ))}
              </>
            )}
          </div>
        )}

        {tab === TAB_WEAPONS && (
          <div className="bag-grid">
            {weapons.length === 0 ? (
              <p className="bag-empty bag-empty-full">暂无武器</p>
            ) : (
              <>
                {weapons.map((w) => (
                  <BagEquipSlot key={w.id} item={w} />
                ))}
                {Array.from({ length: Math.max(0, BAG_SLOTS - weapons.length) }).map((_, i) => (
                  <div key={`e-${i}`} className="bag-slot">
                    <span className="bag-slot-empty" />
                  </div>
                ))}
              </>
            )}
          </div>
        )}
      </div>
    </div>
  )
}
