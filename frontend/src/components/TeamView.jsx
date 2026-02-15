import { useState, useEffect } from 'react'
import { getMyTeam, getMyCharacters, saveTeam } from '../api/client'
import './TeamView.css'

const DEFAULT_PORTRAIT = '/portraits/default.svg'
const SLOT_COUNT = 4
const DRAG_TYPE_CHAR = 'team-char'
const DRAG_TYPE_SLOT = 'team-slot'

export default function TeamView() {
  const [team, setTeam] = useState([])
  const [characters, setCharacters] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [message, setMessage] = useState(null)
  const [dragOverSlot, setDragOverSlot] = useState(null)

  const load = () => {
    setLoading(true)
    Promise.all([getMyTeam(), getMyCharacters()])
      .then(([t, chars]) => {
        setTeam(t || [])
        setCharacters(chars || [])
      })
      .catch(() => setMessage('加载失败'))
      .finally(() => setLoading(false))
  }

  useEffect(() => { load() }, [])

  const getCharById = (id) => characters.find((c) => c.id === id) || null

  const handleDragStartChar = (e, char) => {
    const id = String(char.id)
    e.dataTransfer.setData(DRAG_TYPE_CHAR, id)
    e.dataTransfer.setData('text/plain', id)
    e.dataTransfer.effectAllowed = 'copy'
    e.target.classList.add('team-dragging')
  }

  const handleDragStartSlot = (e, slotIndex, playerCharacterId) => {
    if (playerCharacterId == null) return
    e.dataTransfer.setData(DRAG_TYPE_SLOT, JSON.stringify({ slotIndex, playerCharacterId }))
    e.dataTransfer.effectAllowed = 'move'
    e.target.classList.add('team-dragging')
  }

  const handleDragEnd = (e) => {
    e.target.classList.remove('team-dragging')
    setDragOverSlot(null)
  }

  const handleDragOver = (e, slotIndex) => {
    e.preventDefault()
    e.dataTransfer.dropEffect = 'copy'
    setDragOverSlot(slotIndex)
  }

  const handleDragLeave = () => setDragOverSlot(null)

  const handleDrop = (e, toSlotIndex) => {
    e.preventDefault()
    setDragOverSlot(null)
    const charData = e.dataTransfer.getData(DRAG_TYPE_CHAR) || e.dataTransfer.getData('text/plain')
    const slotData = e.dataTransfer.getData(DRAG_TYPE_SLOT)
    if (charData) {
      const id = isNaN(Number(charData)) ? charData : Number(charData)
      const char = getCharById(id)
      if (char) {
        setTeam((prev) =>
          prev.map((s) => {
            if (s.playerCharacterId == id && s.slotIndex !== toSlotIndex) return { ...s, playerCharacterId: null, character: null }
            if (s.slotIndex === toSlotIndex) return { ...s, playerCharacterId: id, character: char }
            return s
          })
        )
      }
      return
    }
    if (slotData) {
      try {
        const { slotIndex: fromSlot, playerCharacterId } = JSON.parse(slotData)
        const toSlotItem = team.find((s) => s.slotIndex === toSlotIndex)
        const fromSlotItem = team.find((s) => s.slotIndex === fromSlot)
        if (!toSlotItem || !fromSlotItem || fromSlot === toSlotIndex) return
        setTeam((prev) =>
          prev.map((s) => {
            if (s.slotIndex === fromSlot) return { ...s, playerCharacterId: toSlotItem.playerCharacterId, character: toSlotItem.character }
            if (s.slotIndex === toSlotIndex) return { ...s, playerCharacterId: fromSlotItem.playerCharacterId, character: fromSlotItem.character }
            return s
          })
        )
      } catch (_) {}
    }
  }

  const clearSlot = (slotIndex) => {
    setTeam((prev) => prev.map((s) => (s.slotIndex === slotIndex ? { ...s, playerCharacterId: null, character: null } : s)))
  }

  const filledCount = team.filter((s) => s.playerCharacterId != null).length
  const canSave = filledCount >= 1 && !saving

  const handleSave = () => {
    const slots = team.map((s) => ({ slotIndex: s.slotIndex, playerCharacterId: s.playerCharacterId ?? null }))
    if (filledCount < 1) {
      setMessage('至少上阵 1 位角色')
      return
    }
    setSaving(true)
    setMessage(null)
    saveTeam(slots)
      .then(() => setMessage('保存成功'))
      .catch((e) => setMessage(e.message || '保存失败'))
      .finally(() => setSaving(false))
  }

  if (loading) return <div className="team-view-loading">加载中…</div>

  return (
    <div className="team-view">
      <h2 className="team-view-title">配队</h2>
      <p className="team-view-hint">将左侧角色拖入右侧队伍槽位，可拖拽交换。至少 1 位、最多 4 位。</p>

      <div className="team-layout">
        <aside className="team-char-list">
          <span className="team-char-list-label">全部角色</span>
          <div className="team-char-list-grid">
            {characters.map((c) => (
              <div
                key={c.id}
                className="team-char-item"
                draggable
                onDragStart={(e) => handleDragStartChar(e, c)}
                onDragEnd={handleDragEnd}
              >
                <img
                  className="team-char-avatar"
                  src={c.portraitUrl || `/portraits/${c.characterCode || c.id}.png`}
                  alt={c.name}
                  onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_PORTRAIT }}
                  draggable={false}
                />
                <span className="team-char-name">{c.name}</span>
              </div>
            ))}
          </div>
        </aside>

        <section className="team-slots-wrap">
          <span className="team-slots-label">队伍</span>
          <div className="team-slots">
            {Array.from({ length: SLOT_COUNT }, (_, i) => i + 1).map((slotIndex) => {
              const slot = team.find((s) => s.slotIndex === slotIndex) || { slotIndex, playerCharacterId: null, character: null }
              const char = slot.character
              const isDragOver = dragOverSlot === slotIndex
              return (
                <div
                  key={slotIndex}
                  className={`team-slot ${isDragOver ? 'drag-over' : ''}`}
                  onDragEnter={(e) => { e.preventDefault(); setDragOverSlot(slotIndex) }}
                  onDragOver={(e) => handleDragOver(e, slotIndex)}
                  onDragLeave={handleDragLeave}
                  onDrop={(e) => handleDrop(e, slotIndex)}
                >
                  <span className="team-slot-label">位 {slotIndex}</span>
                  {char ? (
                    <>
                      <div
                        className="team-slot-char"
                        draggable
                        onDragStart={(e) => handleDragStartSlot(e, slotIndex, slot.playerCharacterId)}
                        onDragEnd={handleDragEnd}
                      >
                        <img
                          className="team-slot-avatar"
                          src={char.portraitUrl || `/portraits/${char.characterCode || char.id}.png`}
                          alt={char.name}
                          onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_PORTRAIT }}
                          draggable={false}
                        />
                        <span className="team-slot-name">{char.name}</span>
                        <span className="team-slot-meta">Lv.{char.level}</span>
                        {(char.currentExp != null || char.expToNext != null) && (
                          <span className="team-slot-exp">经验 {(char.currentExp ?? 0)}/{(char.expToNext ?? 0)}</span>
                        )}
                      </div>
                      <button
                        type="button"
                        className="team-slot-clear"
                        onClick={(e) => { e.stopPropagation(); clearSlot(slotIndex) }}
                        title="撤离"
                      >
                        撤离
                      </button>
                    </>
                  ) : (
                    <span className="team-slot-empty">拖入角色</span>
                  )}
                </div>
              )
            })}
          </div>
        </section>
      </div>

      <button type="button" className="btn-primary team-save-btn" onClick={handleSave} disabled={!canSave}>
        {saving ? '保存中…' : '保存配队'}
      </button>
      {message && <p className="team-message">{message}</p>}
    </div>
  )
}
