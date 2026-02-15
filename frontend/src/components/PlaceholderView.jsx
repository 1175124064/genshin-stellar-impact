import './PlaceholderView.css'

export default function PlaceholderView({ title, icon }) {
  return (
    <div className="placeholder-view">
      <span className="placeholder-icon">{icon || '📦'}</span>
      <h2 className="placeholder-title">{title}</h2>
      <p className="placeholder-desc">敬请期待</p>
    </div>
  )
}
