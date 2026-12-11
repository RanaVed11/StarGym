import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { PageHead, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import MemberPicker from '../../components/common/MemberPicker'
import RenewModal from '../../components/memberships/RenewModal'
import useFetch from '../../hooks/useFetch'
import { membersApi } from '../../services/endpoints'
import { fmtDate, inr } from '../../utils/format'

export default function Renewals() {
  const [params] = useSearchParams()
  const preId = params.get('memberId')
  const [member, setMember] = useState(null)
  const [renew, setRenew] = useState(null)

  useEffect(() => {
    if (preId) membersApi.get(preId).then(({ data }) => setMember(data)).catch(() => {})
  }, [preId])

  const list = useFetch(() => (member ? membersApi.memberships(member.id) : Promise.resolve({ data: [] })), [member?.id])

  const cols = [
    { key: 'planName', header: 'Plan', className: 'cell-main' },
    { key: 'startDate', header: 'Start', render: (r) => fmtDate(r.startDate) },
    { key: 'endDate', header: 'End', render: (r) => fmtDate(r.endDate) },
    { key: 'finalAmount', header: 'Amount', align: 'right', className: 'num', render: (r) => inr(r.finalAmount) },
    { key: 'pendingAmount', header: 'Pending', align: 'right', className: 'num', render: (r) => inr(r.pendingAmount) },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge value={r.status} /> },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (r) => (
      <div className="actions">
        {r.pendingAmount > 0 && <Link className="btn btn-sm" to={`/collect-payment?memberId=${member.id}&membershipId=${r.id}`}>Collect</Link>}
        {r.status !== 'CANCELLED' && <button className="btn btn-sm btn-primary" onClick={() => setRenew(r)}>Renew</button>}
      </div>) },
  ]

  return (
    <>
      <PageHead title="Membership renewal" subtitle="Find a member, review their memberships and renew." />
      <div className="card section"><MemberPicker value={member} onChange={setMember} autoFocus /></div>
      {member && (
        <>
          <h2 className="section-title">Memberships of {member.fullName}</h2>
          <DataTable columns={cols} rows={list.data} loading={list.loading} error={list.error} onRetry={list.reload}
            emptyTitle="No memberships" emptyText="Assign a plan from the member profile first." caption="Memberships" />
        </>
      )}
      {renew && <RenewModal membership={renew} onClose={() => setRenew(null)} onDone={list.reload} />}
    </>
  )
}
