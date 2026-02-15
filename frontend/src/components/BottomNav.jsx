import './BottomNav.css'

const NAV_ITEMS = [
  { id: 'home', label: '首页', icon: '🏠' },
  { id: 'team', label: '配队', icon: '⚔' },
  { id: 'equipment', label: '装备', icon: '🛡' },
  { id: 'shop', label: '商店', icon: '🛒' },
  { id: 'bag', label: '背包', icon: '🎒' },
  { id: 'gacha', label: '祈愿', icon: '✨' },
  { id: 'characters', label: '角色', icon: '👤' },
]

export default function BottomNav({ current, onChange }) {
  return (
    <nav className="bottom-nav">
      {NAV_ITEMS.map((item) => (
        <button
          key={item.id}
          type="button"
          className={`bottom-nav-item ${current === item.id ? 'active' : ''}`}
          onClick={() => onChange(item.id)}
        >
          <span className="bottom-nav-icon">{item.icon}</span>
          <span className="bottom-nav-label">{item.label}</span>
        </button>
      ))}
    </nav>
  )
}
