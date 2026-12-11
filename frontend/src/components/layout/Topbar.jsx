import { useCallback, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Icon from '../common/Icon'
import NotificationBell from './NotificationBell'
import useOutsideClose from '../../hooks/useOutsideClose'
import { initials } from '../../utils/format'

export default function Topbar({ user, onMenu, onCollapse, onLogout }) {
  const [open, setOpen] = useState(false)
  const [q, setQ] = useState('')
  const ref = useRef(null)
  const navigate = useNavigate()
  const close = useCallback(() => setOpen(false), [])
  useOutsideClose(ref, open, close)

  const search = (e) => {
    e.preventDefault()
    const v = q.trim()
    navigate(v ? `/members?q=${encodeURIComponent(v)}` : '/members')
  }

  return (
    <header className="topbar">
      <button className="btn btn-ghost btn-icon mobile-only" onClick={onMenu} aria-label="Open navigation menu" aria-controls="sidebar"><Icon name="menu" /></button>
      <button className="btn btn-ghost btn-icon desktop-only" onClick={onCollapse} aria-label="Collapse or expand sidebar" aria-controls="sidebar"><Icon name="panel" /></button>
      <form className="search" role="search" onSubmit={search}>
        <label htmlFor="global-search" className="sr-only">Search members</label>
        <input id="global-search" className="input" type="search" placeholder="Search members by name, phone or code" value={q} onChange={(e) => setQ(e.target.value)} />
      </form>
      <span className="spacer" />
      <NotificationBell />
      <div className="profile" ref={ref}>
        <button className="profile-btn" onClick={() => setOpen((o) => !o)} aria-haspopup="true" aria-expanded={open} aria-label="Profile menu">
          <span className="avatar" aria-hidden="true">{initials(user.fullName || user.username)}</span>
          <span className="profile-name desktop-only">
            <span className="cell-main">{user.fullName || user.username}</span>
            <span className="cell-sub">{user.role}</span>
          </span>
        </button>
        {open && (
          <div className="menu" role="menu">
            <div className="menu-info"><div className="cell-main">{user.fullName}</div><div className="cell-sub">@{user.username} · {user.role}</div></div>
            <button role="menuitem" onClick={onLogout}><Icon name="logout" size={16} /> Sign out</button>
          </div>
        )}
      </div>
    </header>
  )
}
