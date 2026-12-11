import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { Confirm, PageHead, Pager, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import AssignMembershipModal from '../../components/memberships/AssignMembershipModal'
import RenewModal from '../../components/memberships/RenewModal'
import useFetch from '../../hooks/useFetch'
import { membershipsApi } from '../../services/endpoints'
import { errMsg, fmtDate, inr } from '../../utils/format'

export default function Memberships() {
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  useEffect(() => { setPage(0) }, [status])
  const { data, loading, error, reload } = useFetch(() => membershipsApi.list({ status: status || undefined, page, size: 10 }), [status, page])
  const [assign, setAssign] = useState(false)
  const [renew, setRenew] = useState(null)
  const [change, setChange] = useState(null) // {m, status}
  const [busy, setBusy] = useState(false)

  const doChange = async () => {
    setBusy(true)
    try {
      await membershipsApi.setStatus(change.m.id, change.status)
      toast.success(`Membership ${change.status.toLowerCase()}`)
      setChange(null); reload()
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  const cols = [
    { key: 'member', header: 'Member', render: (m) => (<><Link className="cell-main" to={`/members/${m.memberId}`}>{m.memberName}</Link><div className="cell-sub">{m.memberCode}</div></>) },
    { key: 'planName', header: 'Plan' },
    { key: 'period', header: 'Period', render: (m) => `${fmtDate(m.startDate)} - ${fmtDate(m.endDate)}` },
    { key: 'finalAmount', header: 'Amount', align: 'right', className: 'num', render: (m) => inr(m.finalAmount) },
    { key: 'pendingAmount', header: 'Pending', align: 'right', className: 'num', render: (m) => inr(m.pendingAmount) },
    { key: 'status', header: 'Status', render: (m) => <StatusBadge value={m.status} /> },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (m) => (
      <div className="actions">
        {m.status !== 'CANCELLED' && <button className="btn btn-sm" onClick={() => setRenew(m)}>Renew</button>}
        {['ACTIVE', 'PENDING_PAYMENT'].includes(m.status) && <button className="btn btn-sm" onClick={() => setChange({ m, status: 'SUSPENDED' })}>Suspend</button>}
        {['ACTIVE', 'PENDING_PAYMENT', 'SUSPENDED'].includes(m.status) && <button className="btn btn-sm btn-danger-outline" onClick={() => setChange({ m, status: 'CANCELLED' })}>Cancel</button>}
      </div>) },
  ]

  return (
    <>
      <PageHead title="Memberships" subtitle="Assign, renew and manage memberships.">
        <button className="btn btn-primary" onClick={() => setAssign(true)}>Assign membership</button>
      </PageHead>
      <div className="toolbar">
        <label className="sr-only" htmlFor="ms-status">Filter by status</label>
        <select id="ms-status" className="select" value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">All statuses</option>
          {['PENDING_PAYMENT', 'ACTIVE', 'EXPIRED', 'SUSPENDED', 'CANCELLED'].map((s) => <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>)}
        </select>
      </div>
      <DataTable columns={cols} rows={data?.content} loading={loading} error={error} onRetry={reload} caption="Memberships"
        emptyTitle="No memberships found" emptyText="Assign a plan to a member to create one." />
      <Pager data={data} onPage={setPage} />
      {assign && <AssignMembershipModal onClose={() => setAssign(false)} onDone={reload} />}
      {renew && <RenewModal membership={renew} onClose={() => setRenew(null)} onDone={reload} />}
      {change && <Confirm title={`${change.status === 'CANCELLED' ? 'Cancel' : 'Suspend'} membership`} danger busy={busy}
        text={`${change.status === 'CANCELLED' ? 'Cancel' : 'Suspend'} ${change.m.memberName}'s ${change.m.planName} membership?`}
        confirmLabel={change.status === 'CANCELLED' ? 'Cancel membership' : 'Suspend'} onConfirm={doChange} onClose={() => setChange(null)} />}
    </>
  )
}
