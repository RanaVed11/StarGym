import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { AsyncState, PageHead, Pager } from '../../components/common/ui'
import { NOTIF_EVENT } from '../../components/layout/NotificationBell'
import useFetch from '../../hooks/useFetch'
import { notificationsApi } from '../../services/endpoints'
import { errMsg, fmtDateTime } from '../../utils/format'

export default function Notifications() {
  const [unreadOnly, setUnreadOnly] = useState(false)
  const [page, setPage] = useState(0)
  useEffect(() => { setPage(0) }, [unreadOnly])
  const { data, loading, error, reload } = useFetch(() => notificationsApi.list({ unreadOnly, page, size: 15 }), [unreadOnly, page])

  const markRead = async (n) => {
    try { await notificationsApi.read(n.id); reload(); window.dispatchEvent(new Event(NOTIF_EVENT)) } catch (e) { toast.error(errMsg(e)) }
  }
  const markAll = async () => {
    try { await notificationsApi.readAll(); toast.success('All notifications marked as read'); reload(); window.dispatchEvent(new Event(NOTIF_EVENT)) } catch (e) { toast.error(errMsg(e)) }
  }

  return (
    <>
      <PageHead title="Notifications" subtitle="Expiry reminders and system alerts.">
        <button className="btn" onClick={markAll}>Mark all as read</button>
      </PageHead>
      <div className="segmented toolbar" role="group" aria-label="Filter notifications">
        <button className={!unreadOnly ? 'active' : ''} aria-pressed={!unreadOnly} onClick={() => setUnreadOnly(false)}>All</button>
        <button className={unreadOnly ? 'active' : ''} aria-pressed={unreadOnly} onClick={() => setUnreadOnly(true)}>Unread</button>
      </div>
      <div className="card flush">
        <AsyncState loading={loading && !data} error={error} onRetry={reload} empty={!!data && !data.content.length}
          emptyTitle={unreadOnly ? 'No unread notifications' : 'No notifications yet'} emptyText="You are all caught up.">
          <ul className="notif-page-list">
            {data?.content.map((n) => (
              <li key={n.id} className={n.read ? '' : 'unread'}>
                <div>
                  <div className="cell-main">{n.title} {!n.read && <span className="badge badge-info">New</span>}</div>
                  <p>{n.message}</p>
                  <div className="cell-sub">{n.type} · {fmtDateTime(n.createdAt)}</div>
                </div>
                {!n.read && <button className="btn btn-sm" onClick={() => markRead(n)}>Mark read</button>}
              </li>
            ))}
          </ul>
        </AsyncState>
      </div>
      <Pager data={data} onPage={setPage} />
    </>
  )
}
