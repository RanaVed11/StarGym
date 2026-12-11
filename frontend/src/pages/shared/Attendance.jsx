import { useState } from 'react'
import { useAuth } from '../../context/AuthContext'
import { PageHead } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import useFetch from '../../hooks/useFetch'
import { attendanceApi } from '../../services/endpoints'
import { fmtTime } from '../../utils/format'
import { Link } from 'react-router-dom'

export const attendanceColumns = [
  { key: 'memberName', header: 'Member', render: (a) => <Link to={`/members/${a.memberId}`} className="cell-main">{a.memberName}</Link> },
  { key: 'memberCode', header: 'Code', className: 'num' },
  { key: 'checkInAt', header: 'Check-in', className: 'num', render: (a) => fmtTime(a.checkInAt) },
  { key: 'checkOutAt', header: 'Check-out', className: 'num', render: (a) => (a.checkOutAt ? fmtTime(a.checkOutAt) : <span className="badge badge-success">Inside</span>) },
  { key: 'recordedBy', header: 'Recorded by' },
]

export default function Attendance() {
  const { isOwner } = useAuth()
  const [view, setView] = useState('today')
  const { data, loading, error, reload } = useFetch(() => (view === 'today' ? attendanceApi.today() : attendanceApi.inside()), [view])

  return (
    <>
      <PageHead title={isOwner ? 'Attendance' : "Today's attendance"} subtitle="Check-ins recorded today.">
        <button className="btn" onClick={reload}>Refresh</button>
      </PageHead>
      <div className="segmented toolbar" role="group" aria-label="Attendance view">
        <button className={view === 'today' ? 'active' : ''} aria-pressed={view === 'today'} onClick={() => setView('today')}>Today</button>
        <button className={view === 'inside' ? 'active' : ''} aria-pressed={view === 'inside'} onClick={() => setView('inside')}>Currently inside</button>
      </div>
      <DataTable columns={attendanceColumns} rows={data} loading={loading} error={error} onRetry={reload} caption="Attendance"
        emptyTitle={view === 'today' ? 'No check-ins yet today' : 'Nobody is inside right now'} />
      {data && <div className="pager"><span>{data.length} {data.length === 1 ? 'entry' : 'entries'}</span></div>}
    </>
  )
}
