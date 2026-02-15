import { useState, useEffect, useRef } from 'react'
import { authMe, authLogout, getCharacters, getSkills, getMyTeam, createBattle, getBattle, executeAction, runEnemyTurn } from './api/client'
import BattleView from './components/BattleView'
import AuthView from './components/AuthView'
import HomeView from './components/HomeView'
import PlaceholderView from './components/PlaceholderView'
import ExploreView from './components/ExploreView'
import ShopView from './components/ShopView'
import BagView from './components/BagView'
import EquipmentView from './components/EquipmentView'
import TeamView from './components/TeamView'
import CharactersView from './components/CharactersView'
import BottomNav from './components/BottomNav'
import './App.css'

function App() {
  const [authChecked, setAuthChecked] = useState(false)
  const [user, setUser] = useState(null)
  const [currentView, setCurrentView] = useState('home')
  const [characters, setCharacters] = useState([])
  const [skills, setSkills] = useState([])
  const [session, setSession] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    authMe()
      .then((res) => {
        if (res.loggedIn && res.user) setUser(res.user)
      })
      .catch(() => setUser(null))
      .finally(() => setAuthChecked(true))
  }, [])

  useEffect(() => {
    if (!user) return
    setLoading(true)
    setError(null)
    Promise.all([getCharacters(), getSkills()])
      .then(([chars, sk]) => {
        setCharacters(chars)
        setSkills(sk)
      })
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [user])

  const startBattle = () => {
    getMyTeam()
      .then((team) => {
        const allyIds = (team || []).map((s) => s.playerCharacterId).filter((id) => id != null)
        if (allyIds.length < 1) {
          setError('请先在配队页上阵至少 1 位角色')
          return
        }
        const enemyIds = characters.filter((c) => c.id && String(c.id).startsWith('enemy-')).map((c) => c.id)
        const enemies = enemyIds.length >= 2 ? [enemyIds[0], enemyIds[1]] : enemyIds.length === 1 ? [enemyIds[0], enemyIds[0]] : []
        if (enemies.length === 0) {
          setError('请确保有敌方角色可选')
          return
        }
        setError(null)
        return createBattle(allyIds, enemies).then(setSession)
      })
      .catch((e) => setError(e.message || '无法开始战斗'))
  }

  /** 地图探索中遭遇敌人时：用当前配队与指定敌人创建战斗并进入战斗视图；slimeId 用于战斗结束后回到地图并让该怪消失 */
  const startBattleWithEnemies = (enemyIds, slimeId) => {
    if (!enemyIds?.length) return
    setPendingDefeatedSlimeId(slimeId ?? null)
    getMyTeam()
      .then((team) => {
        const allyIds = (team || []).map((s) => s.playerCharacterId).filter((id) => id != null)
        if (allyIds.length < 1) {
          setError('请先在配队页上阵至少 1 位角色')
          return
        }
        setError(null)
        return createBattle(allyIds, enemyIds).then((s) => {
          setSession(s)
          setCurrentView('battle')
        })
      })
      .catch((e) => setError(e.message || '无法开始战斗'))
  }

  const [lastHitTargetId, setLastHitTargetId] = useState(null)

  const onAction = (actorId, skillId, targetId) => {
    setLastHitTargetId(targetId)
    return executeAction(session.sessionId, actorId, skillId, targetId)
      .then((newSession) => {
        setSession(newSession)
        setTimeout(() => setLastHitTargetId(null), 700)
      })
      .catch((err) => {
        setTimeout(() => setLastHitTargetId(null), 0)
        throw err
      })
  }

  const refreshBattle = () => {
    if (session?.sessionId) {
      getBattle(session.sessionId).then((newSession) => {
        runEnemyTurnRef.current = false
        autoPlayerRef.current = false
        setSession(newSession)
      })
    }
  }

  const runEnemyTurnRef = useRef(false)
  const autoPlayerRef = useRef(false)
  const ENEMY_TURN_DELAY_MS = 1000
  const AUTO_PLAYER_DELAY_MS = 1200
  const [isAutoBattle, setIsAutoBattle] = useState(false)
  const [showVictoryModal, setShowVictoryModal] = useState(false)
  const [showDefeatModal, setShowDefeatModal] = useState(false)
  /** 从地图进入战斗时记录该怪物的 id，结束后返回地图并让该怪物消失 */
  const [pendingDefeatedSlimeId, setPendingDefeatedSlimeId] = useState(null)
  const [defeatedSlimeIds, setDefeatedSlimeIds] = useState([])

  useEffect(() => {
    if (!isAutoBattle || !session?.sessionId || session.status !== 'IN_PROGRESS') return
    const turnOrder = session.turnOrder || []
    const idx = session.currentActorIndex ?? 0
    const currentId = turnOrder[idx]
    const isPlayerTurn = session.allies?.some((a) => a.id === currentId)
    if (!isPlayerTurn) return
    if (autoPlayerRef.current) return
    const currentActor = [...(session.allies || []), ...(session.enemies || [])].find((c) => c.id === currentId)
    const aliveEnemies = (session.enemies || []).filter((e) => e.currentHp > 0)
    if (!currentActor?.skillIds?.length || !aliveEnemies.length) return
    const skillMap = Object.fromEntries((skills || []).map((s) => [s.id, s]))
    const maxE = currentActor.maxEnergy
    const curE = currentActor.currentEnergy ?? 0
    const canUseUltimate = maxE != null && maxE > 0 && curE >= maxE
    const usableSkillIds = currentActor.skillIds.filter((id) => {
      const skill = skillMap[id]
      if (!skill) return true
      if (skill.type === 'ULTIMATE') return canUseUltimate
      return true
    })
    const pickIds = usableSkillIds.length > 0 ? usableSkillIds : currentActor.skillIds
    const skillId = pickIds[Math.floor(Math.random() * pickIds.length)]
    const target = aliveEnemies[Math.floor(Math.random() * aliveEnemies.length)]
    autoPlayerRef.current = true
    const timer = setTimeout(() => {
      executeAction(session.sessionId, currentId, skillId, target.id)
        .then((newSession) => {
          setSession(newSession)
          setTimeout(() => setSession((prev) => prev ? { ...prev, lastHitTargetId: null, lastDamageAmount: null, lastWasCrit: false } : null), 700)
        })
        .catch(() => {})
        .finally(() => {
          autoPlayerRef.current = false
        })
    }, AUTO_PLAYER_DELAY_MS)
    return () => clearTimeout(timer)
  }, [isAutoBattle, session?.sessionId, session?.status, session?.currentActorIndex, session?.turnOrder, session?.allies, session?.enemies, skills])

  useEffect(() => {
    if (session?.status !== 'IN_PROGRESS') setIsAutoBattle(false)
  }, [session?.status])

  useEffect(() => {
    if (session?.status !== 'VICTORY') {
      setShowVictoryModal(false)
      return
    }
    const t = setTimeout(() => setShowVictoryModal(true), 1600)
    return () => clearTimeout(t)
  }, [session?.status])

  useEffect(() => {
    if (session?.status !== 'DEFEAT') {
      setShowDefeatModal(false)
      return
    }
    const t = setTimeout(() => setShowDefeatModal(true), 1600)
    return () => clearTimeout(t)
  }, [session?.status])

  useEffect(() => {
    if (!session?.sessionId || session.status !== 'IN_PROGRESS') return
    const turnOrder = session.turnOrder || []
    const idx = session.currentActorIndex ?? 0
    const currentId = turnOrder[idx]
    const isEnemyTurn = session.enemies?.some((e) => e.id === currentId)
    if (!isEnemyTurn) return
    if (runEnemyTurnRef.current) return
    runEnemyTurnRef.current = true

    const timer = setTimeout(() => {
      runEnemyTurn(session.sessionId)
        .then((newSession) => {
          setSession(newSession)
        })
        .finally(() => {
          runEnemyTurnRef.current = false
        })
    }, ENEMY_TURN_DELAY_MS)

    return () => clearTimeout(timer)
  }, [session?.sessionId, session?.status, session?.currentActorIndex, session?.turnOrder, session?.enemies])

  if (!authChecked) return <div className="app-loading">加载中…</div>
  if (authChecked && !user) {
    return (
      <AuthView
        onLoginSuccess={() =>
          authMe().then((r) => {
            if (r.loggedIn && r.user) setUser(r.user)
          })
        }
      />
    )
  }

  if (loading && !session && currentView === 'battle') return <div className="app-loading">加载中…</div>
  if (error && currentView === 'battle' && !session) {
    return (
      <div className="app-error">
        <p>{error}</p>
        <p className="hint">请先启动后端：在 backend 目录执行 mvn spring-boot:run</p>
      </div>
    )
  }

  const showBattleArea = currentView === 'battle' && (session || (!loading && !error))
  const navActive = ['battle', 'explore'].includes(currentView) ? 'home' : currentView

  return (
    <div className={`app ${session ? 'app-battle' : ''} ${currentView === 'team' ? 'app-team' : ''} ${currentView === 'explore' ? 'app-explore' : ''} app-with-nav`}>
      <header className="app-header">
        <h1>Genshin: Stellar Impact</h1>
        <p className="subtitle">原神：星穹铁道</p>
        {user && (
          <div className="header-user">
            <span className="header-username">{user.username}</span>
            <button type="button" className="btn-sm header-logout" onClick={() => authLogout().then(() => setUser(null))}>
              退出
            </button>
          </div>
        )}
      </header>

      <main className="app-main">
        {currentView === 'home' && (
          <HomeView
            user={user}
            onSelectBattle={() => setCurrentView('battle')}
            onSelectExplore={() => setCurrentView('explore')}
          />
        )}
        {/* 探索地图始终挂载、仅用 display 隐藏，战斗结束后回到原位置且已击败的怪保持消失 */}
        <div style={{ display: currentView === 'explore' ? 'block' : 'none' }}>
          <ExploreView
            defeatedSlimeIds={defeatedSlimeIds}
            onEncounter={startBattleWithEnemies}
            onRefreshUser={() => authMe().then((res) => { if (res.loggedIn && res.user) setUser(res.user) })}
          />
        </div>
        {currentView === 'bag' && <BagView />}
        {currentView === 'equipment' && <EquipmentView />}
        {currentView === 'shop' && <ShopView user={user} onUserUpdate={() => authMe().then((res) => { if (res.loggedIn && res.user) setUser(res.user) })} />}
        {currentView === 'gacha' && <PlaceholderView title="祈愿" icon="✨" />}
        {currentView === 'characters' && <CharactersView user={user} skills={skills} onUserUpdate={() => authMe().then((res) => { if (res.loggedIn && res.user) setUser(res.user) })} />}
        {currentView === 'team' && <TeamView />}

        {showBattleArea && (
          <>
            {session ? (
              <>
                <BattleView
                  session={session}
                  skills={skills}
                  onAction={onAction}
                  onRefresh={refreshBattle}
                  onNewBattle={() => setSession(null)}
                  lastHitTargetId={session.lastHitTargetId ?? lastHitTargetId}
                  lastDamageAmount={session.lastDamageAmount ?? undefined}
                  lastDamageHits={session.lastDamageHits ?? undefined}
                  lastWasCrit={session.lastWasCrit ?? false}
                  isAutoBattle={isAutoBattle}
                  onToggleAutoBattle={() => setIsAutoBattle((v) => !v)}
                />
                {session.status === 'VICTORY' && showVictoryModal && (
                  <VictoryModal
                    drops={session.battleDrops || []}
                    battleExp={session.battleExp ?? 0}
                    onClose={() => {
                      const fromExplore = pendingDefeatedSlimeId != null
                      if (fromExplore) {
                        setDefeatedSlimeIds((prev) => [...prev, pendingDefeatedSlimeId])
                        setCurrentView('explore')
                        setPendingDefeatedSlimeId(null)
                      } else {
                        setCurrentView('home')
                      }
                      setSession(null)
                      authMe().then((res) => { if (res.loggedIn && res.user) setUser(res.user) })
                    }}
                  />
                )}
                {session.status === 'DEFEAT' && showDefeatModal && (
                  <DefeatModal
                    onClose={() => {
                      const fromExplore = pendingDefeatedSlimeId != null
                      if (fromExplore) {
                        setDefeatedSlimeIds((prev) => [...prev, pendingDefeatedSlimeId])
                        setCurrentView('explore')
                        setPendingDefeatedSlimeId(null)
                      } else {
                        setCurrentView('home')
                      }
                      setSession(null)
                    }}
                  />
                )}
              </>
            ) : (
              <section className="start-section">
                <button className="btn-primary" onClick={startBattle}>
                  开始战斗
                </button>
                <button type="button" className="btn-sm" style={{ marginTop: '0.5rem' }} onClick={() => setCurrentView('home')}>
                  返回首页
                </button>
                {error && <p className="error-msg">{error}</p>}
              </section>
            )}
          </>
        )}
      </main>

      {user && (
        <BottomNav
          current={navActive}
          onChange={(id) => { setCurrentView(id); if (id === 'home') setSession(null) }}
        />
      )}
    </div>
  )
}

function DefeatModal({ onClose }) {
  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-content defeat-modal" onClick={(e) => e.stopPropagation()}>
        <h2 className="defeat-title">战斗失败</h2>
        <p className="defeat-subtitle">我方全员被击败…</p>
        <button type="button" className="btn-primary defeat-btn" onClick={onClose}>
          确定
        </button>
      </div>
    </div>
  )
}

const DROP_ICONS = { '摩拉': '/mora.png', '史莱姆凝液': '/slime_condensate.png' }

function VictoryModal({ drops, battleExp, onClose }) {
  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-content victory-modal" onClick={(e) => e.stopPropagation()}>
        <h2 className="victory-title">战斗胜利</h2>
        <p className="victory-subtitle">获得掉落物：</p>
        <ul className="victory-drops">
          {battleExp > 0 && (
            <li>
              <span className="drop-name">经验</span>
              <span className="drop-qty">+{battleExp}</span>
            </li>
          )}
          {drops.length > 0 ? (
            drops.map((d, i) => (
              <li key={d.id || i}>
                {DROP_ICONS[d.name] && <img src={DROP_ICONS[d.name]} alt="" className="drop-icon" />}
                <span className="drop-name">{d.name}</span>
                <span className="drop-qty">×{d.quantity}</span>
              </li>
            ))
          ) : (
            !battleExp && <li className="no-drops">无</li>
          )}
        </ul>
        <button type="button" className="btn-primary victory-btn" onClick={onClose}>
          确定
        </button>
      </div>
    </div>
  )
}

export default App
