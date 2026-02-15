import { useState, useEffect } from 'react'
import { getMyCharacters, addCharacterExp } from '../api/client'
import { getElementIconUrl } from '../constants/elementIcons'
import LevelUpModal from './LevelUpModal'
import './CharactersView.css'

const DEFAULT_PORTRAIT = '/portraits/default.svg'

const SKILL_TYPE_LABEL = { BASIC: '普攻', SKILL: '战技', ULTIMATE: '终结技', PASSIVE: '被动' }

export default function CharactersView({ user, skills = [], onUserUpdate }) {
  const skillMap = Object.fromEntries((skills || []).map((s) => [s.id, s]))
  const [characters, setCharacters] = useState([])
  const [selected, setSelected] = useState(null)
  const [loading, setLoading] = useState(true)
  const [expAmount, setExpAmount] = useState('')
  const [expSubmitting, setExpSubmitting] = useState(false)
  const [expMessage, setExpMessage] = useState(null)
  const [levelUpData, setLevelUpData] = useState(null)

  const loadCharacters = (keepSelectedId) => {
    getMyCharacters()
      .then((list) => {
        const arr = list || []
        setCharacters(arr)
        if (arr.length > 0) {
          const next = keepSelectedId != null ? arr.find((c) => c.id === keepSelectedId) : null
          setSelected(next || arr[0])
        }
      })
      .catch(() => setCharacters([]))
  }

  useEffect(() => {
    setLoading(true)
    getMyCharacters()
      .then((list) => {
        setCharacters(list || [])
        if (list?.length > 0 && !selected) setSelected(list[0])
      })
      .catch(() => setCharacters([]))
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    if (characters.length > 0 && !characters.find((c) => c.id === selected?.id)) {
      setSelected(characters[0])
    }
  }, [characters, selected?.id])

  const storedExp = user?.storedExp ?? 0

  const handleAddExp = () => {
    const amount = parseInt(expAmount, 10)
    if (!selected || !amount || amount < 1) {
      setExpMessage('请输入有效经验数量')
      return
    }
    if (amount > storedExp) {
      setExpMessage('积累战斗经验不足')
      return
    }
    setExpSubmitting(true)
    setExpMessage(null)
    const charId = selected.id
    addCharacterExp(charId, amount)
      .then((data) => {
        setExpAmount('')
        loadCharacters(charId)
        onUserUpdate?.()
        setExpMessage('已添加经验')
        if (data && data.levelUp && data.character) {
          setLevelUpData({
            character: data.character,
            previousLevel: data.previousLevel,
            newLevel: data.newLevel,
            previousStats: data.previousStats,
            newStats: data.newStats,
          })
        }
      })
      .catch((e) => setExpMessage(e.message || '添加失败'))
      .finally(() => setExpSubmitting(false))
  }

  if (loading) return <div className="characters-view-loading">加载中…</div>

  return (
    <div className="characters-view">
      <aside className="characters-sidebar">
        {characters.map((c) => (
          <button
            key={c.id}
            type="button"
            className={`characters-avatar-wrap ${selected?.id === c.id ? 'selected' : ''}`}
            onClick={() => setSelected(c)}
            title={c.name}
          >
            <img
              className="characters-avatar"
              src={c.portraitUrl || `/portraits/${c.characterCode || c.id}.png`}
              alt={c.name}
              onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_PORTRAIT }}
            />
          </button>
        ))}
      </aside>
      <section className="characters-detail">
        {selected ? (
          <>
            <div className="characters-detail-header">
              <img
                className="characters-detail-portrait"
                src={selected.portraitUrl || `/portraits/${selected.characterCode || selected.id}.png`}
                alt={selected.name}
                onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_PORTRAIT }}
              />
              <div className="characters-detail-title">
                <h2 className="characters-detail-name">{selected.name}</h2>
                <span className="characters-detail-element">
                  {getElementIconUrl(selected.element) && (
                    <img src={getElementIconUrl(selected.element)} alt="" className="characters-detail-element-icon" />
                  )}
                  {selected.element || '—'}
                  {selected.weaponType && <span className="characters-detail-weapon-type"> · {selected.weaponType}</span>}
                </span>
              </div>
            </div>
            <div className="characters-detail-stored-exp">
              积累战斗经验：<strong>{storedExp}</strong>（战斗获得，可分配给角色升级）
            </div>
            <dl className="characters-detail-stats">
              <dt>等级</dt>
              <dd>Lv.{selected.level ?? 1}</dd>
              <dt>当前经验</dt>
              <dd>{(selected.currentExp ?? 0)} / {(selected.expToNext ?? 0)}</dd>
              <dt>生命</dt>
              <dd>{selected.maxHp ?? 0}</dd>
              <dt>攻击</dt>
              <dd>{selected.attack ?? 0}</dd>
              <dt>防御</dt>
              <dd>{selected.defense ?? 0}</dd>
              <dt>速度</dt>
              <dd>{selected.speed ?? 0}</dd>
              <dt>暴击率</dt>
              <dd>{((selected.critRate ?? 0) * 100).toFixed(0)}%</dd>
              <dt>暴击伤害</dt>
              <dd>{((selected.critDamage ?? 0) * 100).toFixed(0)}%</dd>
            </dl>
            <div className="characters-detail-skills">
              <h3 className="characters-detail-skills-title">技能</h3>
              {(selected.passiveIds?.length > 0) && (
                <div className="characters-detail-skill-group">
                  <span className="characters-detail-skill-type">被动</span>
                  <ul className="characters-detail-skill-list">
                    {(selected.passiveIds || []).map((id) => {
                      const s = skillMap[id]
                      return s ? (
                        <li key={id} className="characters-detail-skill-item">
                          <strong>{s.name}</strong>
                          {s.description && <span className="characters-detail-skill-desc">：{s.description}</span>}
                        </li>
                      ) : null
                    })}
                  </ul>
                </div>
              )}
              {(selected.skillIds?.length > 0) && (
                <div className="characters-detail-skill-group">
                  <span className="characters-detail-skill-type">普攻 / 战技 / 终结技</span>
                  <ul className="characters-detail-skill-list">
                    {(selected.skillIds || []).map((id) => {
                      const s = skillMap[id]
                      if (!s || s.type === 'PASSIVE') return null
                      return (
                        <li key={id} className="characters-detail-skill-item">
                          <strong>{SKILL_TYPE_LABEL[s.type] ?? s.type}</strong> {s.name}
                          {s.description && <span className="characters-detail-skill-desc">：{s.description}</span>}
                        </li>
                      )
                    })}
                  </ul>
                </div>
              )}
            </div>
            <div className="characters-detail-add-exp">
              <label className="characters-add-exp-label">给该角色添加经验</label>
              <div className="characters-add-exp-slider-wrap">
                <input
                  type="range"
                  min={0}
                  max={Math.max(0, storedExp)}
                  value={expAmount === '' ? 0 : Math.min(storedExp, parseInt(expAmount, 10) || 0)}
                  onChange={(e) => setExpAmount(e.target.value)}
                  className="characters-add-exp-slider"
                  disabled={expSubmitting || storedExp < 1}
                />
                <span className="characters-add-exp-slider-value">
                  {expAmount === '' ? 0 : Math.min(storedExp, parseInt(expAmount, 10) || 0)} / {storedExp}
                </span>
              </div>
              <div className="characters-add-exp-row">
                <input
                  type="number"
                  min={1}
                  max={storedExp}
                  value={expAmount}
                  onChange={(e) => setExpAmount(e.target.value)}
                  placeholder={`最多 ${storedExp}`}
                  className="characters-add-exp-input"
                  disabled={expSubmitting || storedExp < 1}
                />
                <button
                  type="button"
                  className="btn-primary characters-add-exp-btn"
                  onClick={handleAddExp}
                  disabled={expSubmitting || storedExp < 1 || !expAmount.trim()}
                >
                  {expSubmitting ? '提交中…' : '添加'}
                </button>
              </div>
              {expMessage && <p className="characters-add-exp-msg">{expMessage}</p>}
            </div>
          </>
        ) : (
          <p className="characters-detail-empty">暂无角色，请先获取角色</p>
        )}
      </section>
      {levelUpData && (
        <LevelUpModal
          character={levelUpData.character}
          previousLevel={levelUpData.previousLevel}
          newLevel={levelUpData.newLevel}
          previousStats={levelUpData.previousStats}
          newStats={levelUpData.newStats}
          onClose={() => setLevelUpData(null)}
        />
      )}
    </div>
  )
}
