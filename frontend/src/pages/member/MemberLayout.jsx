import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import Icon from '../../components/common/Icon'
import { useAuth } from '../../context/AuthContext'
import useFetch from '../../hooks/useFetch'
import { meApi } from '../../services/endpoints'

const LINKS = [
  ['/member', 'Dashboard', true], ['/member/plans', 'Plans & Renew'], ['/member/payments', 'Payments'],
  ['/member/attendance', 'Attendance'], ['/member/notifications', 'Notifications'],
]

/** Simple top-navigation shell for members. The dashboard data is loaded once here and shared with the pages. */
export default function MemberLayout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const dash = useFetch(() => meApi.dashboard())
  const unread = dash.data?.unreadNotifications || 0
  return (
    <div className="m-app">
      <a className="skip-link" href="#main">Skip to content</a>
      <header className="m-top">
        <span className="lp-brand"><span className="brand-mark"><Icon name="pulse" color="#fff" size={20} /></span><span>{dash.data?.gym?.gymName || 'StarGym'}</span></span>
        <nav aria-label="Member navigation" className="m-nav">
          {LINKS.map(([to, label, end]) => (
            <NavLink key={to} to={to} end={end} className={({ isActive }) => `m-link ${isActive ? 'active' : ''}`}>
              {label}{to.endsWith('notifications') && unread > 0 && <span className="m-badge">{unread}</span>}
            </NavLink>
          ))}
        </nav>
        <span className="spacer" />
        <span className="m-user">{user?.fullName}</span>
        <button className="btn btn-sm" onClick={() => { logout(); navigate('/login', { replace: true }) }}>Sign out</button>
      </header>
      <main className="m-main" id="main" tabIndex={-1}><Outlet context={dash} /></main>
    </div>
  )
}
