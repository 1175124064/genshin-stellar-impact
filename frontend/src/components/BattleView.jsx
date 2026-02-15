import { useState, useMemo } from 'react'
import { createPortal } from 'react-dom'
import { getElementIconUrl } from '../constants/elementIcons'
import './BattleView.css'

const STATUS_TEXT = {
  IN_PROGRESS: '战斗中',
  VICTORY: '胜利',
  DEFEAT: '失败',
}

const DEFAULT_PORTRAIT = '/portraits/default.svg'

/** 基本属性悬停：说明文案 */
const ATTR_DESC = {
  hp: '当前生命 / 生命上限。受治疗与伤害影响。',
  attack: '影响普攻、战技、终结技的伤害。部分被动（如提瓦特之星）会按百分比提升编队攻击力。',
  defense: '减少所受伤害。减伤率 ≈ 防御/(防御+200)。部分被动会提升防御。',
  speed: '决定行动条顺序，数值越高越先行动。',
  energy: '普攻+10、战技+20、受击根据伤害+5或+15。终结技需满能量并消耗全部。',
  critRate: '普攻/战技/终结技造成暴击的概率（0–100%）。',
  critDamage: '暴击时伤害额外加成（如50%即最终伤害×1.5）。',
}

/** 根据当前单位计算该属性的运算过程文案 */
function getAttrFormula(attr, unit) {
  if (!unit) return ''
  switch (attr) {
    case 'hp':
      return `当前 ${Math.max(0, unit.currentHp)} / ${unit.maxHp}（受伤害与治疗影响）`
    case 'attack': {
      const base = unit.baseAttack ?? unit.attack
      const cur = unit.attack ?? 0
      if (base != null && base !== cur && base > 0) {
        const pct = Math.round(((cur / base) - 1) * 100)
        return `基础 ${base} × (1 + 被动加成 ${pct}%) = ${cur}`
      }
      return `当前 ${cur}（无被动加成）`
    }
    case 'defense': {
      const base = unit.baseDefense ?? unit.defense
      const cur = unit.defense ?? 0
      if (base != null && base !== cur && base > 0) {
        const pct = Math.round(((cur / base) - 1) * 100)
        return `基础 ${base} × (1 + 被动加成 ${pct}%) = ${cur}`
      }
      return `当前 ${cur}（无被动加成）`
    }
    case 'speed':
      return `当前 ${unit.speed ?? '—'}（无被动加成）`
    case 'energy':
      return `当前 ${unit.currentEnergy ?? 0} / ${unit.maxEnergy}（普攻+10、战技+20、受击+5或+15）`
    case 'critRate':
      return `当前 ${unit.critRate != null ? Math.round(unit.critRate * 100) : 0}%（基础暴击率）`
    case 'critDamage':
      return `当前 ${unit.critDamage != null ? Math.round(unit.critDamage * 100) : 0}%（基础暴击伤害）`
    default:
      return ''
  }
}

function AttrRow({ label, value, tooltipDesc, tooltipFormula, onHoverStart, onHoverMove, onHoverEnd }) {
  const hasTooltip = tooltipDesc || tooltipFormula
  const handleEnter = (e) => {
    if (hasTooltip && onHoverStart) onHoverStart(tooltipDesc, tooltipFormula, e.clientX, e.clientY)
  }
  const handleMove = (e) => {
    if (hasTooltip && onHoverMove) onHoverMove(e.clientX, e.clientY)
  }
  const handleLeave = () => {
    if (onHoverEnd) onHoverEnd()
  }
  return (
    <div
      className="battle-detail-attr-row"
      onMouseEnter={handleEnter}
      onMouseMove={handleMove}
      onMouseLeave={handleLeave}
    >
      <span className="battle-detail-attr-label">{label}</span>
      <span className="battle-detail-attr-value">{value}</span>
    </div>
  )
}

function BattleView({ session, skills, onAction, onRefresh, onNewBattle, lastHitTargetId, lastDamageAmount, lastDamageHits, lastWasCrit, isAutoBattle, onToggleAutoBattle }) {
  const [selectedSkillId, setSelectedSkillId] = useState(null)
  const [detailUnit, setDetailUnit] = useState(null)
  const [detailPanel, setDetailPanel] = useState('attr')
  const [attrTooltip, setAttrTooltip] = useState({ show: false, desc: '', formula: '', x: 0, y: 0 })

  const attrTooltipHandlers = useMemo(() => ({
    onHoverStart: (desc, formula, x, y) => setAttrTooltip({ show: true, desc: desc || '', formula: formula || '', x, y }),
    onHoverMove: (x, y) => setAttrTooltip((t) => (t.show ? { ...t, x, y } : t)),
    onHoverEnd: () => setAttrTooltip((t) => ({ ...t, show: false })),
  }), [])

  const skillMap = useMemo(() => {
    const m = {}
    skills.forEach((s) => (m[s.id] = s))
    return m
  }, [skills])

  const allies = session.allies || []
  const enemies = session.enemies || []
  const turnOrder = session.turnOrder || []
  const currentActorId = turnOrder[session.currentActorIndex]
  const isMyTurn = allies.some((c) => c.id === currentActorId) && session.status === 'IN_PROGRESS'
  const currentActor = useMemo(
    () => [...allies, ...enemies].find((c) => c.id === currentActorId),
    [allies, enemies, currentActorId]
  )
  const aliveEnemies = enemies.filter((e) => e.currentHp > 0)
  const canAct = isMyTurn && currentActor && currentActor.currentHp > 0 && allies.some((c) => c.id === currentActorId)
  const currentActorMaxEnergy = currentActor?.maxEnergy ?? 100
  const currentActorEnergy = currentActor?.currentEnergy ?? 0
  const canUseUltimate = currentActorEnergy >= currentActorMaxEnergy && currentActorMaxEnergy > 0

  return (
    <div className="battle-view">
      <div className="battle-toolbar">
        <span className="round">第 {session.currentRound ?? 1} 回合</span>
        <span className={`status status-${session.status?.toLowerCase()}`}>
          {STATUS_TEXT[session.status] || session.status}
        </span>
        <button
          type="button"
          className={`btn-sm ${isAutoBattle ? 'btn-auto-on' : ''}`}
          onClick={onToggleAutoBattle}
          disabled={session.status !== 'IN_PROGRESS'}
        >
          {isAutoBattle ? '自动战斗中' : '自动战斗'}
        </button>
        <button type="button" className="btn-sm" onClick={onRefresh}>
          刷新
        </button>
        <button type="button" className="btn-sm" onClick={onNewBattle}>
          新战斗
        </button>
      </div>

      {/* 上方：横板战斗区 - 左我方 右敌方 */}
      <div className="battle-stage">
        <div className="stage-side stage-allies">
          {allies.map((c) => (
            <StageUnit
              key={c.id}
              char={c}
              isHit={c.id === lastHitTargetId}
              damageAmounts={c.id === lastHitTargetId
                ? (Array.isArray(lastDamageHits) && lastDamageHits.length > 0 ? lastDamageHits : (lastDamageAmount != null ? [lastDamageAmount] : null))
                : null}
              isCrit={c.id === lastHitTargetId ? lastWasCrit : false}
              isAlly
              showEnergy
              onPortraitClick={() => { setDetailUnit(c); setDetailPanel('attr') }}
            />
          ))}
        </div>
        <div className="stage-side stage-enemies">
          {enemies.map((c) => (
            <StageEnemy
              key={c.id}
              char={c}
              isHit={c.id === lastHitTargetId}
              damageAmounts={c.id === lastHitTargetId
                ? (Array.isArray(lastDamageHits) && lastDamageHits.length > 0 ? lastDamageHits : (lastDamageAmount != null ? [lastDamageAmount] : null))
                : null}
              isCrit={c.id === lastHitTargetId ? lastWasCrit : false}
              selectable={!!(selectedSkillId && canAct && c.currentHp > 0)}
              onSelect={selectedSkillId && canAct && c.currentHp > 0
                ? () => {
                    const p = onAction(currentActor.id, selectedSkillId, c.id)
                    if (p && typeof p.then === 'function') p.then(() => setSelectedSkillId(null)).catch(() => setSelectedSkillId(null))
                    else setSelectedSkillId(null)
                  }
                : undefined}
              onPortraitClick={() => { setDetailUnit(c); setDetailPanel('attr') }}
            />
          ))}
        </div>
      </div>

      {/* 点击立绘弹出：两列 = 基本属性（含悬停计算说明）+ 技能 */}
      {detailUnit && (
        <div className="battle-detail-overlay" onClick={() => { setDetailUnit(null); setAttrTooltip({ show: false }) }} role="dialog" aria-modal="true" aria-label="角色属性">
          <div className="battle-detail-modal" onClick={(e) => e.stopPropagation()}>
            <button type="button" className="battle-detail-close" onClick={() => { setDetailUnit(null); setAttrTooltip({ show: false }) }} aria-label="关闭">×</button>
            <div className="battle-detail-left">
              <div className="battle-detail-portrait-wrap">
                <img
                  className="battle-detail-portrait"
                  src={detailUnit.portraitUrl || `/portraits/${detailUnit.id}.png`}
                  alt={detailUnit.name}
                  onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_PORTRAIT }}
                />
              </div>
              <div className="battle-detail-tabs">
                <button type="button" className={`battle-detail-tab ${detailPanel === 'attr' ? 'active' : ''}`} onClick={() => setDetailPanel('attr')}>基本属性</button>
                <button type="button" className={`battle-detail-tab ${detailPanel === 'skill' ? 'active' : ''}`} onClick={() => setDetailPanel('skill')}>技能</button>
              </div>
            </div>
            <div className="battle-detail-body">
              <h3 className="battle-detail-name">{detailUnit.name}</h3>
              <span className="battle-detail-element">
                {getElementIconUrl(detailUnit.element) && (
                  <img src={getElementIconUrl(detailUnit.element)} alt="" className="battle-detail-element-icon" />
                )}
                {detailUnit.element || '—'}
              </span>
              <div className="battle-detail-content">
                {detailPanel === 'attr' && (
                  <div className="battle-detail-attr-list">
                    <AttrRow label="生命" value={`${Math.max(0, detailUnit.currentHp)} / ${detailUnit.maxHp}`} tooltipDesc={ATTR_DESC.hp} tooltipFormula={getAttrFormula('hp', detailUnit)} {...attrTooltipHandlers} />
                    <AttrRow label="攻击" value={detailUnit.attack ?? '—'} tooltipDesc={ATTR_DESC.attack} tooltipFormula={getAttrFormula('attack', detailUnit)} {...attrTooltipHandlers} />
                    <AttrRow label="防御" value={detailUnit.defense ?? '—'} tooltipDesc={ATTR_DESC.defense} tooltipFormula={getAttrFormula('defense', detailUnit)} {...attrTooltipHandlers} />
                    <AttrRow label="速度" value={detailUnit.speed ?? '—'} tooltipDesc={ATTR_DESC.speed} tooltipFormula={getAttrFormula('speed', detailUnit)} {...attrTooltipHandlers} />
                    {(detailUnit.maxEnergy != null && detailUnit.maxEnergy > 0) && (
                      <AttrRow label="能量" value={`${detailUnit.currentEnergy ?? 0} / ${detailUnit.maxEnergy}`} tooltipDesc={ATTR_DESC.energy} tooltipFormula={getAttrFormula('energy', detailUnit)} {...attrTooltipHandlers} />
                    )}
                    <AttrRow label="暴击率" value={detailUnit.critRate != null ? `${Math.round(detailUnit.critRate * 100)}%` : '—'} tooltipDesc={ATTR_DESC.critRate} tooltipFormula={getAttrFormula('critRate', detailUnit)} {...attrTooltipHandlers} />
                    <AttrRow label="暴击伤害" value={detailUnit.critDamage != null ? `${Math.round(detailUnit.critDamage * 100)}%` : '—'} tooltipDesc={ATTR_DESC.critDamage} tooltipFormula={getAttrFormula('critDamage', detailUnit)} {...attrTooltipHandlers} />
                  </div>
                )}
                {detailPanel === 'skill' && (
                  <div className="battle-detail-skill-list">
                    {(detailUnit.passiveIds || []).map((id) => {
                      const s = skillMap[id]
                      return s ? (
                        <div key={id} className="battle-detail-skill-item">
                          <span className="battle-detail-skill-tag passive">被动</span>
                          <strong>{s.name}</strong>
                          {s.description && <span className="battle-detail-skill-desc">：{s.description}</span>}
                        </div>
                      ) : null
                    })}
                    {(detailUnit.skillIds || []).map((id) => {
                      const s = skillMap[id]
                      if (!s || s.type === 'PASSIVE') return null
                      const typeLabel = s.type === 'BASIC' ? '普攻' : s.type === 'SKILL' ? '战技' : '终结技'
                      return (
                        <div key={id} className="battle-detail-skill-item">
                          <span className={`battle-detail-skill-tag ${s.type === 'ULTIMATE' ? 'ultimate' : ''}`}>{typeLabel}</span>
                          <strong>{s.name}</strong>
                          {s.description && <span className="battle-detail-skill-desc">：{s.description}</span>}
                        </div>
                      )
                    })}
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* 属性说明提示：Portal 挂到 body；外层只做定位，内层框随内容增高，整体在鼠标上方 */}
      {attrTooltip.show && createPortal(
        <div
          style={{
            position: 'fixed',
            left: attrTooltip.x,
            top: attrTooltip.y,
            transform: 'translate(-50%, -100%)',
            marginTop: '-8px',
            zIndex: 10002,
            pointerEvents: 'none',
          }}
        >
          <div
            style={{
              width: '280px',
              maxWidth: '90vw',
              padding: '0.5rem 0.65rem',
              fontSize: '0.75rem',
              lineHeight: 1.45,
              color: 'var(--text, #e4e4e7)',
              background: 'var(--bg, #1a1a1e)',
              border: '1px solid var(--border, #444)',
              borderRadius: '6px',
              boxShadow: '0 4px 12px rgba(0, 0, 0, 0.4)',
              whiteSpace: 'normal',
              wordBreak: 'break-word',
              overflowWrap: 'break-word',
              boxSizing: 'border-box',
              height: 'fit-content',
              minHeight: 'fit-content',
              overflow: 'visible',
            }}
          >
            {attrTooltip.desc && <div style={{ display: 'block', color: 'var(--text-muted, #888)', marginBottom: attrTooltip.formula ? '0.35rem' : 0 }}>{attrTooltip.desc}</div>}
            {attrTooltip.formula && <div style={{ display: 'block', color: 'var(--accent, #6ab)', fontWeight: 600 }}>{attrTooltip.formula}</div>}
          </div>
        </div>,
        document.body
      )}

      {/* 下方：角色面板 - 左：小头像+姓名+血条 右：操作区 */}
      <div className={`control-panel ${currentActor && allies.some((c) => c.id === currentActor.id) ? 'actor-ally' : 'actor-enemy'}`}>
        <div className="panel-left">
          {currentActor ? (
            <>
              <div className="panel-avatar-wrap">
                <img
                  className="panel-avatar"
                  src={currentActor.portraitUrl || `/portraits/${currentActor.id}.png`}
                  alt={currentActor.name}
                  onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_PORTRAIT }}
                />
              </div>
              <div className="panel-info">
                <span className="panel-name">{currentActor.name}</span>
                <span className="panel-element">
                  {getElementIconUrl(currentActor.element) && (
                    <img src={getElementIconUrl(currentActor.element)} alt="" className="panel-element-icon" />
                  )}
                  {currentActor.element}
                </span>
                <div className="panel-hp">
                  <div className="panel-hp-bar" style={{ width: `${currentActor.maxHp > 0 ? (100 * currentActor.currentHp) / currentActor.maxHp : 0}%` }} />
                  <span className="panel-hp-text">{currentActor.currentHp} / {currentActor.maxHp}</span>
                </div>
                {(currentActor.maxEnergy != null && currentActor.maxEnergy > 0) && (
                  <div className="panel-energy-wrap">
                    <div className="panel-energy">
                      <div className="panel-energy-bar" style={{ width: `${(currentActorMaxEnergy > 0 ? (100 * (currentActor.currentEnergy ?? 0)) / currentActorMaxEnergy : 0)}%` }} />
                    </div>
                    <span className="panel-energy-text">能量 {(currentActor.currentEnergy ?? 0)} / {currentActorMaxEnergy}</span>
                  </div>
                )}
              </div>
            </>
          ) : (
            <span className="panel-wait">等待行动...</span>
          )}
        </div>
        <div className="panel-right">
          {canAct && currentActor && skillMap ? (
            <div className="panel-actions">
              {selectedSkillId ? (
                <div className="action-select-target">
                  <p className="action-hint">已选技能：{skillMap[selectedSkillId]?.name}，点击上方敌方立绘释放</p>
                  <button type="button" className="btn-sm" onClick={() => setSelectedSkillId(null)}>取消</button>
                </div>
              ) : (
                <div className="panel-skill-buttons">
                  {(currentActor.skillIds || [])
                    .map((id) => skillMap[id])
                    .filter(Boolean)
                    .map((skill) => {
                      const isUltimate = skill.type === 'ULTIMATE'
                      const disabled = isUltimate && !canUseUltimate
                      const energyPct = isUltimate && currentActorMaxEnergy > 0
                        ? (100 * currentActorEnergy) / currentActorMaxEnergy
                        : 100
                      return (
                        <button
                          key={skill.id}
                          type="button"
                          className={`btn-skill-circle ${isUltimate ? 'btn-skill-ultimate' : ''} ${disabled ? 'disabled' : ''} ${isUltimate && canUseUltimate ? 'ultimate-ready' : ''}`}
                          onClick={() => !disabled && setSelectedSkillId(skill.id)}
                          disabled={disabled}
                          title={disabled && isUltimate ? '能量未满' : skill.name}
                        >
                          {isUltimate && (
                            <span className="skill-ultimate-fill" style={{ height: `${energyPct}%` }} aria-hidden />
                          )}
                          <span className="skill-circle-label">{skill.name}</span>
                        </button>
                      )
                    })}
                </div>
              )}
            </div>
          ) : (
            <span className="panel-turn-hint">
              {session.status === 'IN_PROGRESS' ? (isMyTurn ? '请先选择技能，再点击敌方立绘释放' : '敌方回合') : ''}
            </span>
          )}
        </div>
      </div>

      <div className="battle-log">
        <h3>战斗日志</h3>
        <ul>
          {(session.battleLog || []).slice(-8).reverse().map((line, i) => (
            <li key={i}>{line}</li>
          ))}
        </ul>
      </div>
    </div>
  )
}

/** 横板战斗区 - 我方大立绘 + 旁边基本信息（姓名、血条、能量条） */
function StageUnit({ char, isHit, damageAmounts, isCrit, isAlly, showEnergy, onPortraitClick }) {
  const portraitSrc = char.portraitUrl || `/portraits/${char.id}.png`
  const pct = char.maxHp > 0 ? (100 * char.currentHp) / char.maxHp : 0
  const maxE = char.maxEnergy ?? 100
  const curE = char.currentEnergy ?? 0
  const energyPct = maxE > 0 ? (100 * curE) / maxE : 0
  const isDefeated = char.currentHp <= 0
  const hits = Array.isArray(damageAmounts) ? damageAmounts : (damageAmounts != null ? [damageAmounts] : null)
  if (isDefeated && !isHit) return null
  const hitKey = isHit && hits?.length ? `hit-${hits.join('-')}` : ''
  return (
    <div className={`stage-unit stage-ally-unit ${isHit ? 'hit' : ''} ${isDefeated ? 'defeated' : ''}`} key={hitKey ? `${char.id}-${hitKey}` : undefined}>
      <div className="stage-portrait-wrap stage-portrait-clickable" role="button" tabIndex={0} onClick={onPortraitClick} onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); onPortraitClick?.() } }} aria-label={`查看${char.name}属性`}>
        <img
          className="stage-portrait"
          src={portraitSrc}
          alt={char.name}
          onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_PORTRAIT }}
        />
        {isHit && <div className="unit-hit-overlay" key={hitKey || 'hit'} aria-hidden />}
        {hits?.length > 0 && (
          <div className="damage-popup-wrap multi-hit">
            {isCrit && <span className="damage-popup-label crit">暴击</span>}
            {hits.map((amount, i) => (
              <span
                key={`${amount}-${i}`}
                className={`damage-popup damage-popup-segment ${isCrit ? 'crit' : ''}`}
                style={{ animationDelay: `${i * 0.08}s` }}
              >
                -{amount}
              </span>
            ))}
          </div>
        )}
      </div>
      <div className="stage-ally-info">
        <span className="stage-ally-name">{char.name}</span>
        <span className="stage-ally-meta">
          Lv.{char.level ?? 1}
          {(char.expToNext != null && char.expToNext > 0) && (
            <span className="stage-ally-exp"> · {char.currentExp ?? 0}/{char.expToNext}</span>
          )}
        </span>
        <span className="stage-ally-element">
          {getElementIconUrl(char.element) && <img src={getElementIconUrl(char.element)} alt="" className="stage-element-icon" />}
          {char.element}
        </span>
        <div className="stage-unit-hp-wrap">
          <div className="stage-unit-hp">
            <div className="stage-unit-hp-bar ally" style={{ width: `${pct}%` }} />
          </div>
          <span className="stage-unit-hp-text">{Math.max(0, char.currentHp)} / {char.maxHp}</span>
        </div>
        {showEnergy && maxE > 0 && (
          <div className="stage-unit-energy-wrap">
            <div className="stage-unit-energy">
              <div className="stage-unit-energy-bar" style={{ width: `${energyPct}%` }} />
            </div>
            <span className="stage-unit-energy-text">{curE}/{maxE}</span>
          </div>
        )}
      </div>
    </div>
  )
}

/** 横板战斗区 - 敌方大立绘 + 旁边基本信息（可点击选为目标或查看属性；怪物用两半结构，击倒时斩断+渐变消失） */
function StageEnemy({ char, isHit, damageAmounts, isCrit, selectable, onSelect, onPortraitClick }) {
  const portraitSrc = char.portraitUrl || `/portraits/${char.id}.png`
  const pct = char.maxHp > 0 ? (100 * Math.max(0, char.currentHp)) / char.maxHp : 0
  const maxE = char.maxEnergy ?? 100
  const curE = char.currentEnergy ?? 0
  const energyPct = maxE > 0 ? (100 * curE) / maxE : 0
  const isDefeated = char.currentHp <= 0
  const hits = Array.isArray(damageAmounts) ? damageAmounts : (damageAmounts != null ? [damageAmounts] : null)
  if (isDefeated && !isHit) return null
  const hitKey = isHit && hits?.length ? `hit-${hits.join('-')}` : ''
  const handlePortraitClick = selectable ? onSelect : onPortraitClick
  return (
    <div className={`stage-unit stage-enemy-unit ${isHit ? 'hit' : ''} ${isDefeated ? 'defeated' : ''} ${selectable ? 'selectable' : ''}`} key={hitKey ? `${char.id}-${hitKey}` : undefined}>
      <div
        className="stage-portrait-wrap stage-enemy-portrait stage-portrait-clickable"
        role="button"
        tabIndex={0}
        onClick={handlePortraitClick}
        onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); handlePortraitClick?.() } }}
        aria-label={selectable ? `选择${char.name}为目标` : `查看${char.name}属性`}
      >
        <div className="slash-half slash-top" style={{ backgroundImage: `url(${portraitSrc})` }} aria-hidden />
        <div className="slash-half slash-bottom" style={{ backgroundImage: `url(${portraitSrc})` }} aria-hidden />
        {isDefeated && <div className="slash-line" aria-hidden />}
        {isHit && <div className="unit-hit-overlay" key={hitKey || 'hit'} aria-hidden />}
        {hits?.length > 0 && (
          <div className="damage-popup-wrap multi-hit">
            {isCrit && <span className="damage-popup-label crit">暴击</span>}
            {hits.map((amount, i) => (
              <span
                key={`${amount}-${i}`}
                className={`damage-popup damage-popup-segment ${isCrit ? 'crit' : ''}`}
                style={{ animationDelay: `${i * 0.08}s` }}
              >
                -{amount}
              </span>
            ))}
          </div>
        )}
      </div>
      <div className="stage-enemy-info">
        <span className="stage-enemy-name">{char.name}</span>
        <span className="stage-enemy-element">
          {getElementIconUrl(char.element) && <img src={getElementIconUrl(char.element)} alt="" className="stage-element-icon" />}
          {char.element}
        </span>
        <div className="stage-unit-hp-wrap">
          <div className="stage-unit-hp">
            <div className="stage-unit-hp-bar enemy" style={{ width: `${pct}%` }} />
          </div>
          <span className="stage-unit-hp-text">{Math.max(0, char.currentHp)} / {char.maxHp}</span>
        </div>
        {maxE > 0 && (
          <div className="stage-unit-energy-wrap">
            <div className="stage-unit-energy">
              <div className="stage-unit-energy-bar enemy" style={{ width: `${energyPct}%` }} />
            </div>
            <span className="stage-unit-energy-text">{curE}/{maxE}</span>
          </div>
        )}
      </div>
    </div>
  )
}

export default BattleView
