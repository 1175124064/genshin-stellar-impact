import { useState, useRef, useEffect, useCallback } from 'react'
import { getOpenedChests, openChest } from '../api/client'
import './ExploreView.css'

const MAP_WIDTH = 3200
const MAP_HEIGHT = 2400
const FENCE_MARGIN = 56
const INNER_LEFT = FENCE_MARGIN
const INNER_TOP = FENCE_MARGIN
const INNER_RIGHT = MAP_WIDTH - FENCE_MARGIN
const INNER_BOTTOM = MAP_HEIGHT - FENCE_MARGIN
const INNER_WIDTH = INNER_RIGHT - INNER_LEFT
const INNER_HEIGHT = INNER_BOTTOM - INNER_TOP
const MOVE_SPEED = 8
const ARRIVAL_THRESHOLD = 12

/** 固定地图数据：地形区域、树木、野怪、宝箱（不再随机变化） */
const MAP_DATA = {
  regions: [
    { id: 'grass-1', x: INNER_LEFT, y: INNER_TOP, width: INNER_WIDTH, height: INNER_HEIGHT, type: 'grass' },
    { id: 'forest-1', x: 200, y: 200, width: 620, height: 520, type: 'forest' },
    { id: 'forest-2', x: 2200, y: 180, width: 700, height: 500, type: 'forest' },
    { id: 'sand-1', x: 2400, y: 400, width: 500, height: 600, type: 'sand' },
    { id: 'sand-2', x: 120, y: 1200, width: 400, height: 450, type: 'sand' },
    { id: 'water-1', x: 100, y: 1800, width: 800, height: 400, type: 'water' },
    { id: 'water-2', x: 2600, y: 1600, width: 450, height: 500, type: 'water' },
  ],
  trees: [
    { id: 'tree-1', x: 380, y: 420 }, { id: 'tree-2', x: 520, y: 280 }, { id: 'tree-3', x: 280, y: 380 },
    { id: 'tree-4', x: 600, y: 450 }, { id: 'tree-5', x: 450, y: 320 }, { id: 'tree-6', x: 2350, y: 350 },
    { id: 'tree-7', x: 2520, y: 280 }, { id: 'tree-8', x: 2680, y: 420 }, { id: 'tree-9', x: 2480, y: 520 },
    { id: 'tree-10', x: 2620, y: 320 }, { id: 'tree-11', x: 800, y: 600 }, { id: 'tree-12', x: 1100, y: 400 },
    { id: 'tree-13', x: 1400, y: 800 }, { id: 'tree-14', x: 1700, y: 500 }, { id: 'tree-15', x: 2000, y: 900 },
    { id: 'tree-16', x: 600, y: 1100 }, { id: 'tree-17', x: 900, y: 1400 }, { id: 'tree-18', x: 1300, y: 1200 },
    { id: 'tree-19', x: 1600, y: 1500 }, { id: 'tree-20', x: 1900, y: 1300 }, { id: 'tree-21', x: 2200, y: 1100 },
    { id: 'tree-22', x: 500, y: 1600 }, { id: 'tree-23', x: 1800, y: 600 }, { id: 'tree-24', x: 2400, y: 700 },
    { id: 'tree-25', x: 700, y: 350 }, { id: 'tree-26', x: 1500, y: 350 }, { id: 'tree-27', x: 2700, y: 600 },
    { id: 'tree-28', x: 320, y: 600 }, { id: 'tree-29', x: 1200, y: 700 }, { id: 'tree-30', x: 2100, y: 400 },
    { id: 'tree-31', x: 1000, y: 1000 }, { id: 'tree-32', x: 2800, y: 450 }, { id: 'tree-33', x: 400, y: 800 },
    { id: 'tree-34', x: 2300, y: 800 }, { id: 'tree-35', x: 750, y: 850 },
  ],
  slimes: [
    { id: 'slime-1', x: 350, y: 500, enemyId: 'enemy-001' }, { id: 'slime-2', x: 550, y: 400, enemyId: 'enemy-002' },
    { id: 'slime-3', x: 2400, y: 550, enemyId: 'enemy-001' }, { id: 'slime-4', x: 2650, y: 400, enemyId: 'enemy-002' },
    { id: 'slime-5', x: 1200, y: 550, enemyId: 'enemy-001' }, { id: 'slime-6', x: 1600, y: 700, enemyId: 'enemy-002' },
    { id: 'slime-7', x: 900, y: 1200, enemyId: 'enemy-001' }, { id: 'slime-8', x: 1800, y: 1400, enemyId: 'enemy-002' },
    { id: 'slime-9', x: 600, y: 1400, enemyId: 'enemy-001' }, { id: 'slime-10', x: 2100, y: 1000, enemyId: 'enemy-002' },
    { id: 'slime-11', x: 1400, y: 400, enemyId: 'enemy-001' }, { id: 'slime-12', x: 2700, y: 550, enemyId: 'enemy-002' },
  ],
  chests: [
    { id: 'chest-1', x: 480, y: 360 }, { id: 'chest-2', x: 2550, y: 380 }, { id: 'chest-3', x: 1350, y: 650 },
    { id: 'chest-4', x: 1000, y: 1150 }, { id: 'chest-5', x: 1950, y: 1250 }, { id: 'chest-6', x: 550, y: 950 },
    { id: 'chest-7', x: 2300, y: 650 }, { id: 'chest-8', x: 1650, y: 450 }, { id: 'chest-9', x: 750, y: 1300 },
  ],
}

function clampToInner(x, y) {
  return {
    x: Math.max(INNER_LEFT, Math.min(INNER_RIGHT, x)),
    y: Math.max(INNER_TOP, Math.min(INNER_BOTTOM, y)),
  }
}

export default function ExploreView({ defeatedSlimeIds = [], onEncounter, onRefreshUser }) {
  const containerRef = useRef(null)
  const targetRef = useRef(null)
  /** 点击怪物/宝箱时记录，角色到达目标后再触发 */
  const pendingEncounterRef = useRef(null)
  const pendingChestRef = useRef(null)
  const toTriggerEncounterRef = useRef(null)
  const toTriggerChestRef = useRef(null)
  const [player, setPlayer] = useState(() => ({
    x: (INNER_LEFT + INNER_RIGHT) / 2,
    y: (INNER_TOP + INNER_BOTTOM) / 2,
  }))
  const [target, setTarget] = useState(null)
  const [showMinimap, setShowMinimap] = useState(false)
  const [containerSize, setContainerSize] = useState({ w: 400, h: 300 })

  const { regions, trees, slimes, chests } = MAP_DATA
  const [openedChestIds, setOpenedChestIds] = useState(new Set())
  const [chestMessage, setChestMessage] = useState(null)
  const [loadingChest, setLoadingChest] = useState(null)

  useEffect(() => {
    getOpenedChests().then((ids) => setOpenedChestIds(new Set(ids))).catch(() => {})
  }, [])

  const handleOpenChest = useCallback(
    async (e, chestId) => {
      e.stopPropagation()
      if (openedChestIds.has(chestId) || loadingChest) return
      setLoadingChest(chestId)
      setChestMessage(null)
      try {
        const res = await openChest(chestId)
        if (res.alreadyOpened) {
          setChestMessage('该宝箱已经开启过了')
          setOpenedChestIds((prev) => new Set(prev).add(chestId))
        } else {
          setChestMessage(`获得 ${res.mora} 摩拉，${res.primogems} 原石`)
          setOpenedChestIds((prev) => new Set(prev).add(chestId))
          onRefreshUser?.()
        }
      } catch (err) {
        setChestMessage(err.message || '开启失败')
      } finally {
        setLoadingChest(null)
      }
      setTimeout(() => setChestMessage(null), 3500)
    },
    [openedChestIds, loadingChest, onRefreshUser]
  )

  const updateSize = useCallback(() => {
    if (containerRef.current) {
      const rect = containerRef.current.getBoundingClientRect()
      setContainerSize({ w: rect.width, h: rect.height })
    }
  }, [])

  useEffect(() => {
    updateSize()
    const ro = new ResizeObserver(updateSize)
    if (containerRef.current) ro.observe(containerRef.current)
    return () => ro.disconnect()
  }, [updateSize])

  useEffect(() => {
    targetRef.current = target
  }, [target])

  /** 到达目标后触发待办的战斗/开宝箱（由 movement 里设置 toTrigger*Ref，这里执行） */
  useEffect(() => {
    if (toTriggerEncounterRef.current) {
      const slime = toTriggerEncounterRef.current
      toTriggerEncounterRef.current = null
      setTarget(null)
      targetRef.current = null
      onEncounter?.([slime.enemyId], slime.id)
    }
    if (toTriggerChestRef.current) {
      const chestId = toTriggerChestRef.current
      toTriggerChestRef.current = null
      setTarget(null)
      targetRef.current = null
      handleOpenChest({ stopPropagation: () => {} }, chestId)
    }
  }, [player.x, player.y, onEncounter, handleOpenChest])

  useEffect(() => {
    let rafId = 0
    const loop = () => {
      const t = targetRef.current
      if (t == null) return
      setPlayer((prev) => {
        const dx = t.x - prev.x
        const dy = t.y - prev.y
        const dist = Math.sqrt(dx * dx + dy * dy)
        if (dist < ARRIVAL_THRESHOLD) {
          targetRef.current = null
          if (pendingEncounterRef.current) {
            toTriggerEncounterRef.current = pendingEncounterRef.current
            pendingEncounterRef.current = null
          }
          if (pendingChestRef.current) {
            toTriggerChestRef.current = pendingChestRef.current
            pendingChestRef.current = null
          }
          return { x: t.x, y: t.y }
        }
        const u = MOVE_SPEED / dist
        let nx = prev.x + dx * u
        let ny = prev.y + dy * u
        nx = Math.max(INNER_LEFT, Math.min(INNER_RIGHT, nx))
        ny = Math.max(INNER_TOP, Math.min(INNER_BOTTOM, ny))
        return { x: nx, y: ny }
      })
      rafId = requestAnimationFrame(loop)
    }
    if (target != null) rafId = requestAnimationFrame(loop)
    return () => cancelAnimationFrame(rafId)
  }, [target])

  const handleMapClick = (e) => {
    if (!containerRef.current) return
    pendingEncounterRef.current = null
    pendingChestRef.current = null
    const rect = containerRef.current.getBoundingClientRect()
    const cx = e.clientX - rect.left
    const cy = e.clientY - rect.top
    const worldX = player.x - containerSize.w / 2 + cx
    const worldY = player.y - containerSize.h / 2 + cy
    const { x: clampedX, y: clampedY } = clampToInner(worldX, worldY)
    setTarget({ x: clampedX, y: clampedY })
    targetRef.current = { x: clampedX, y: clampedY }
  }

  /** 点击怪物：只设为目标点，角色走到后再触发战斗 */
  const handleSlimeClick = (e, s) => {
    e.stopPropagation()
    if (defeatedSlimeIds.includes(s.id)) return
    pendingEncounterRef.current = s
    pendingChestRef.current = null
    setTarget({ x: s.x, y: s.y })
    targetRef.current = { x: s.x, y: s.y }
  }

  /** 点击宝箱：只设为目标点，角色走到后再开宝箱 */
  const handleChestClick = (e, c) => {
    e.stopPropagation()
    if (openedChestIds.has(c.id) || loadingChest) return
    pendingChestRef.current = c.id
    pendingEncounterRef.current = null
    setTarget({ x: c.x, y: c.y })
    targetRef.current = { x: c.x, y: c.y }
  }

  const tx = -player.x + containerSize.w / 2
  const ty = -player.y + containerSize.h / 2

  const minimapScale = 0.08
  const minimapW = MAP_WIDTH * minimapScale
  const minimapH = MAP_HEIGHT * minimapScale

  return (
    <div className="explore-view" ref={containerRef}>
      <div
        className="explore-map"
        style={{
          width: MAP_WIDTH,
          height: MAP_HEIGHT,
          transform: `translate(${tx}px, ${ty}px)`,
        }}
        onClick={handleMapClick}
        role="button"
        tabIndex={0}
        aria-label="点击地图移动"
      >
        {regions.map((r) => (
          <div
            key={r.id}
            className={`explore-region explore-region-${r.type}`}
            style={{
              left: r.x,
              top: r.y,
              width: r.width,
              height: r.height,
            }}
            aria-hidden
          />
        ))}
        <div
          className="explore-player"
          style={{
            left: player.x,
            top: player.y,
            transform: 'translate(-50%, -50%)',
          }}
        />
        {target && (
          <div
            className="explore-target"
            style={{
              left: target.x,
              top: target.y,
              transform: 'translate(-50%, -50%)',
            }}
          />
        )}
        <div className="explore-fence explore-fence-top" aria-hidden />
        <div className="explore-fence explore-fence-bottom" aria-hidden />
        <div className="explore-fence explore-fence-left" aria-hidden />
        <div className="explore-fence explore-fence-right" aria-hidden />
        {trees.map((t) => (
          <div
            key={t.id}
            className="explore-tree"
            style={{ left: t.x, top: t.y, transform: 'translate(-50%, -100%)' }}
            aria-hidden
          />
        ))}
        {slimes.filter((s) => !defeatedSlimeIds.includes(s.id)).map((s) => (
          <div
            key={s.id}
            className="explore-slime"
            style={{ left: s.x, top: s.y, transform: 'translate(-50%, -50%)' }}
            title="点击移动至怪物处，到达后进入战斗"
            role="button"
            tabIndex={0}
            onClick={(e) => handleSlimeClick(e, s)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault()
                handleSlimeClick(e, s)
              }
            }}
          />
        ))}
        {chests.map((c) => (
          <div
            key={c.id}
            className={`explore-chest ${openedChestIds.has(c.id) ? 'explore-chest-opened' : ''} ${loadingChest === c.id ? 'explore-chest-loading' : ''}`}
            style={{ left: c.x, top: c.y, transform: 'translate(-50%, -50%)' }}
            title={openedChestIds.has(c.id) ? '已开启' : '点击移动至宝箱处，到达后自动开启'}
            role="button"
            tabIndex={0}
            onClick={(e) => handleChestClick(e, c)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault()
                handleChestClick(e, c)
              }
            }}
            aria-label={openedChestIds.has(c.id) ? '宝箱已开启' : '移动至宝箱'}
          />
        ))}
      </div>

      {chestMessage && (
        <div className="explore-chest-toast" role="status">
          {chestMessage}
        </div>
      )}

      <button
        type="button"
        className="explore-minimap-btn"
        onClick={() => setShowMinimap((v) => !v)}
        aria-label={showMinimap ? '关闭小地图' : '打开小地图'}
      >
        🗺
      </button>

      {showMinimap && (
        <div className="explore-minimap-overlay" onClick={() => setShowMinimap(false)}>
          <div className="explore-minimap-box" onClick={(e) => e.stopPropagation()}>
            <div
              className="explore-minimap-map"
              style={{
                width: MAP_WIDTH,
                height: MAP_HEIGHT,
                transform: `scale(${minimapScale})`,
                transformOrigin: '0 0',
              }}
            />
            <div
              className="explore-minimap-player"
              style={{
                left: player.x * minimapScale,
                top: player.y * minimapScale,
              }}
            />
            <p className="explore-minimap-hint">点击空白处关闭</p>
          </div>
        </div>
      )}
    </div>
  )
}
