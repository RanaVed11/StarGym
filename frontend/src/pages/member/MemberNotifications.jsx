import { useOutletContext } from 'react-router-dom'
import toast from 'react-hot-toast'
import { AsyncState, PageHead } from '../../components/common/ui'
import useFetch from '../../hooks/useFetch'
import { meApi } from '../../services/endpoints'
import { errMsg, fmtDateTime } from '../../utils/format'

export default function MemberNotifications() {
  const dash = useOutletContext()
  const list = useFetch(() => meApi.notifications({ page: 0, size: 50 }))
  const read = async (n) => {
    if (n.read) return
    try { await meApi.readNotification(n.id); list.reload(); dash.reload() } catch (e) { toast.error(errMsg(e)) }
  }
  return (
    <>
      <PageHead title="Notifications" subtitle="Reminders and updates from your gym." />
      <AsyncState loading={list.loading && !list.data} error={list.error} onRetry={list.reload} empty={list.data?.content?.length === 0}
        emptyTitle="You are all caught up" emptyText="New notifications appear here." rows={4}>
        <ul className="notif-page">
          {list.data?.content.map((n) => (
            <li key={n.id}>
              <button className={`notif-item ${n.read ? '' : 'unread'}`} onClick={() => read(n)}>
                <span className="cell-main">{n.title}</span>
                <span className="notif-msg">{n.message}</span>
                <span className="cell-sub">{fmtDateTime(n.createdAt)}{n.read ? '' : ' · tap to mark as read'}</span>
              </button>
            </li>
          ))}
        </ul>
      </AsyncState>
    </>
  )
}
