import { useOutletContext } from 'react-router-dom'
import { PageHead } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import { fmtDate, fmtTime } from '../../utils/format'

export default function MemberAttendance() {
  const dash = useOutletContext()
  const cols = [
    { key: 'date', header: 'Date', render: (r) => fmtDate(r.date) },
    { key: 'in', header: 'Check-in', className: 'num', render: (r) => fmtTime(r.checkInAt) },
    { key: 'out', header: 'Check-out', className: 'num', render: (r) => (r.checkOutAt ? fmtTime(r.checkOutAt) : 'Still inside') },
  ]
  return (
    <>
      <PageHead title="My attendance" subtitle="Your latest visits." />
      <DataTable columns={cols} rows={dash.data?.attendance} loading={dash.loading && !dash.data} error={dash.error} onRetry={dash.reload}
        caption="My attendance" emptyTitle="No visits yet" emptyText="Your check-ins will appear here." />
    </>
  )
}
