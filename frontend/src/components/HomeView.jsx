import './HomeView.css'

export default function HomeView({ user, onSelectBattle, onSelectExplore }) {
  const level = user?.level ?? 1
  const currentExp = user?.currentExp ?? 0
  const expToNext = user?.expToNext ?? (level < 100 ? 10 * level : 0)
  const mora = user?.mora ?? 0
  const storedExp = user?.storedExp ?? 0
  const primogems = user?.primogems ?? 0

  return (
    <div className="home-view">
      <div className="home-profile">
        <div className="profile-card">
          <span className="profile-label">等级</span>
          <span className="profile-value">Lv.{level}</span>
        </div>
        <div className="profile-card profile-card-exp">
          <span className="profile-label">升级经验</span>
          <span className="profile-value">{currentExp}/{expToNext}</span>
        </div>
        <div className="profile-card">
          <span className="profile-label">积累战斗经验</span>
          <span className="profile-value">{storedExp.toLocaleString()}</span>
        </div>
        <div className="profile-card profile-card-currency">
          <span className="profile-label">摩拉 · 原石</span>
          <span className="profile-currency-row">
            <span className="profile-value-with-icon">
              <img src="/mora.png" alt="" className="profile-icon" />
              <span className="mora">{mora.toLocaleString()}</span>
            </span>
            <span className="profile-value-with-icon">
              <img src="/primogem.png" alt="" className="profile-icon" />
              <span className="primogems">{primogems.toLocaleString()}</span>
            </span>
          </span>
        </div>
      </div>

      <section className="home-modes">
        <h2 className="modes-title">选择模式</h2>
        <div className="mode-cards">
          <button type="button" className="mode-card mode-battle" onClick={onSelectBattle}>
            <span className="mode-icon">⚔</span>
            <span className="mode-name">战斗</span>
            <span className="mode-desc">回合制战斗</span>
          </button>
          <button type="button" className="mode-card mode-explore" onClick={onSelectExplore}>
            <span className="mode-icon">🗺</span>
            <span className="mode-name">地图探索</span>
            <span className="mode-desc">即将开放</span>
          </button>
        </div>
      </section>
    </div>
  )
}
