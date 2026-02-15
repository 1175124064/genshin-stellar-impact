import './LevelUpModal.css'

const DEFAULT_PORTRAIT = '/portraits/default.svg'

const STAT_LABELS = {
  level: '等级',
  maxHp: '生命',
  attack: '攻击',
  defense: '防御',
  speed: '速度',
  critRate: '暴击率',
  critDamage: '暴击伤害',
}

function formatStatValue(key, value) {
  if (value == null) return '—'
  if (key === 'critRate' || key === 'critDamage') return `${(Number(value) * 100).toFixed(0)}%`
  return String(value)
}

export default function LevelUpModal({ character, previousLevel, newLevel, previousStats, newStats, onClose }) {
  if (!character) return null
  const portraitUrl = character.portraitUrl || `/portraits/${character.characterCode || character.id}.png`

  const statKeys = ['maxHp', 'attack', 'defense', 'speed', 'critRate', 'critDamage']

  return (
    <div className="level-up-overlay" onClick={onClose} role="dialog" aria-modal="true" aria-labelledby="level-up-title">
      <div className="level-up-modal" onClick={(e) => e.stopPropagation()}>
        <h2 id="level-up-title" className="level-up-title">升级</h2>
        <div className="level-up-body">
          <div className="level-up-portrait-wrap">
            <img
              className="level-up-portrait"
              src={portraitUrl}
              alt={character.name}
              onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_PORTRAIT }}
            />
            <span className="level-up-name">{character.name}</span>
          </div>
          <div className="level-up-changes">
            <div className="level-up-level-row">
              <span className="level-up-level-label">等级</span>
              <span className="level-up-level-value">
                Lv.{previousLevel} → Lv.{newLevel}
              </span>
            </div>
            {previousStats && newStats && statKeys.map((key) => {
              const prev = previousStats[key]
              const next = newStats[key]
              const changed = prev !== next
              return (
                <div key={key} className={`level-up-stat-row ${changed ? 'changed' : ''}`}>
                  <span className="level-up-stat-label">{STAT_LABELS[key] || key}</span>
                  <span className="level-up-stat-value">
                    {formatStatValue(key, prev)}
                    {changed ? ' → ' : ''}
                    {changed ? formatStatValue(key, next) : ''}
                  </span>
                </div>
              )
            })}
          </div>
        </div>
        <button type="button" className="btn-primary level-up-btn" onClick={onClose}>
          确定
        </button>
      </div>
    </div>
  )
}
