import { useEffect, useState } from 'react'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import Sidebar from '../components/layout/Sidebar'
import Topbar from '../components/layout/Topbar'
import { useAuth } from '../context/AuthContext'
import { OWNER_NAV, STAFF_NAV } from './navigation'

export default function AppLayout() {
  const { user, isOwner, logout } = useAuth()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [collapsed, setCollapsed] = useState(false)
  const [drawer, setDrawer] = useState(false)

  useEffect(() => { setDrawer(false) }, [pathname])

  const toggleCollapse = () => setCollapsed((c) => !c)
  const signOut = () => { logout(); navigate('/login', { replace: true }) }

  return (
    <div className={`app ${collapsed ? 'collapsed' : ''} ${drawer ? 'drawer-open' : ''}`}>
      <a className="skip-link" href="#main">Skip to content</a>
      <Sidebar items={isOwner ? OWNER_NAV : STAFF_NAV} pathname={pathname} onNavigate={() => setDrawer(false)} />
      <div className="scrim" onClick={() => setDrawer(false)} aria-hidden="true" />
      <div className="main-col">
        <Topbar user={user} onMenu={() => setDrawer(true)} onCollapse={toggleCollapse} onLogout={signOut} />
        <main className="content" id="main" tabIndex={-1}><Outlet /></main>
      </div>
    </div>
  )
}
