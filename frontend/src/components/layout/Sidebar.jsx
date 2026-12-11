import { Link } from 'react-router-dom'
import Icon from '../common/Icon'
import { isActive } from '../../layouts/navigation'

export default function Sidebar({ items, pathname, onNavigate }) {
  return (
    <aside className="sidebar" id="sidebar" aria-label="Primary">
      <div className="brand">
        <span className="brand-mark"><Icon name="pulse" color="#fff" size={20} /></span>
        <span className="brand-text">StarGym</span>
      </div>
      <nav className="nav" aria-label="Main navigation">
        {items.map((it) => {
          const active = isActive(it, pathname)
          return (
            <Link key={it.to} to={it.to} title={it.label} onClick={onNavigate}
              className={`nav-link ${active ? 'active' : ''}`} aria-current={active ? 'page' : undefined}>
              <Icon name={it.icon} />
              <span className="nav-label">{it.label}</span>
            </Link>
          )
        })}
      </nav>
    </aside>
  )
}
