import { useCallback, useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import Icon from '../common/Icon'
import useOutsideClose from '../../hooks/useOutsideClose'
import { notificationsApi } from '../../services/endpoints'
import { fmtDateTime } from '../../utils/format'

export const NOTIF_EVENT = 'stargym:notifications-changed'

export default function NotificationBell() {
  const [count, setCount] = useState(0)
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState(null)
  const [err, setErr] = useState(false)
  const ref = useRef(null)
  const close = useCallback(() => setOpen(false), [])
  useOutsideClose(ref, open, close)

  const loadCount = useCallback(() => {
    notificationsApi.unread().then(({ data }) => setCount(data.count || 0)).catch(() => {})
  }, [])

  useEffect(() => {
    loadCount()
    const t = setInterval(loadCount, 60000)
    window.addEventListener(NOTIF_EVENT, loadCount)
    return () => { clearInterval(t); window.removeEventListener(NOTIF_EVENT, loadCount) }
  }, [loadCount])

  const toggle = () => {
    const next = !open
    setOpen(next)
    if (next) {
      setErr(false); setItems(null)
      notificationsApi.list({ page: 0, size: 6 }).then(({ data }) => setItems(data.content)).catch(() => setErr(true))
    }
  }

  const markRead = async (n) => {
    if (n.read) return
    try {
      await notificationsApi.read(n.id)
      setItems((l) => l.map((x) => (x.id === n.id ? { ...x, read: true } : x)))
      loadCount()
    } catch { /* ignore; the page offers retry */ }
  }

  const markAll = async () => {
    try {
      await notificationsApi.readAll()
      setItems((l) => l?.map((x) => ({ ...x, read: true })))
      setCount(0)
      window.dispatchEvent(new Event(NOTIF_EVENT))
    } catch { setErr(true) }
  }

  return (
    <div className="bell" ref={ref}>
      <button className="btn btn-ghost btn-icon" onClick={toggle} aria-haspopup="true" aria-expanded={open}
        aria-label={count ? `Notifications, ${count} unread` : 'Notifications'}>
        <Icon name="bell" size={20} />
        {count > 0 && <span className="bell-count" aria-hidden="true">{count > 99 ? '99+' : count}</span>}
      </button>
      {open && (
        <div className="menu notif-menu" role="region" aria-label="Recent notifications">
          <div className="notif-menu-head">
            <strong>Notifications</strong>
            <button className="btn btn-sm btn-ghost" onClick={markAll} disabled={!count}>Mark all read</button>
          </div>
          {err && <p className="notif-note alert-error">Could not load notifications.</p>}
          {!err && items === null && <p className="notif-note muted">Loading...</p>}
          {!err && items?.length === 0 && <p className="notif-note muted">You are all caught up.</p>}
          <ul className="notif-list">
            {items?.map((n) => (
              <li key={n.id}>
                <button className={`notif-item ${n.read ? '' : 'unread'}`} onClick={() => markRead(n)}>
                  <span className="cell-main">{n.title}</span>
                  <span className="notif-msg">{n.message}</span>
                  <span className="cell-sub">{fmtDateTime(n.createdAt)}</span>
                </button>
              </li>
            ))}
          </ul>
          <Link className="notif-all" to="/notifications" onClick={close}>View all notifications</Link>
        </div>
      )}
    </div>
  )
}
