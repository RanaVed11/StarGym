import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import toast from 'react-hot-toast'
import { AsyncState, Confirm, PageHead, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import AssignMembershipModal from '../../components/memberships/AssignMembershipModal'
import RenewModal from '../../components/memberships/RenewModal'
import { useAuth } from '../../context/AuthContext'
import useFetch from '../../hooks/useFetch'
import { attendanceApi, membersApi, paymentsApi } from '../../services/endpoints'
import { errMsg, fmtDate, fmtDateTime, fmtTime, inr } from '../../utils/format'

const Detail = ({ label, value }) => (<div><dt>{label}</dt><dd>{value || '-'}</dd></div>)

export default function MemberProfile() {
  const { id } = useParams()
  const { isOwner } = useAuth()
  const member = useFetch(() => membersApi.get(id), [id])
  const memberships = useFetch(() => membersApi.memberships(id), [id])
  const payments = useFetch(() => paymentsApi.list({ memberId: id, page: 0, size: 50 }), [id])
  const attendance = useFetch(() => attendanceApi.forMember(id), [id])
  const [assign, setAssign] = useState(false)
  const [renew, setRenew] = useState(null)
  const [pendingStatus, setPendingStatus] = useState(null)
  const [busy, setBusy] = useState(false)

  const m = member.data
  const refreshAll = () => { member.reload(); memberships.reload() }

  const changeStatus = async () => {
    setBusy(true)
    try {
      await membersApi.setStatus(id, pendingStatus)
      toast.success(`Member marked ${pendingStatus.toLowerCase()}`)
      setPendingStatus(null)
      member.reload()
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  const msCols = [
    { key: 'planName', header: 'Plan', className: 'cell-main' },
    { key: 'startDate', header: 'Start', render: (r) => fmtDate(r.startDate) },
    { key: 'endDate', header: 'End', render: (r) => fmtDate(r.endDate) },
    { key: 'finalAmount', header: 'Amount', align: 'right', className: 'num', render: (r) => inr(r.finalAmount) },
    { key: 'paidAmount', header: 'Paid', align: 'right', className: 'num', render: (r) => inr(r.paidAmount) },
    { key: 'pendingAmount', header: 'Pending', align: 'right', className: 'num', render: (r) => inr(r.pendingAmount) },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge value={r.status} /> },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (r) => (
      <div className="actions">
        {r.pendingAmount > 0 && r.status !== 'CANCELLED' && <Link className="btn btn-sm" to={`/collect-payment?memberId=${id}&membershipId=${r.id}`}>Collect</Link>}
        {r.status !== 'CANCELLED' && <button className="btn btn-sm" onClick={() => setRenew(r)}>Renew</button>}
      </div>) },
  ]
  const payCols = [
    { key: 'receiptNo', header: 'Receipt', className: 'num' },
    { key: 'paidAt', header: 'Date', render: (r) => fmtDateTime(r.paidAt) },
    { key: 'type', header: 'Type', render: (r) => <StatusBadge value={r.type} /> },
    { key: 'method', header: 'Method' },
    { key: 'amount', header: 'Amount', align: 'right', className: 'num', render: (r) => inr(r.amount) },
    { key: 'collectedBy', header: 'Collected by' },
    { key: 'v', header: 'Verification', render: (r) => ({ CASH_CONFIRMED: 'Cash confirmed', MANUAL: 'Manual', AUTOMATIC: 'Automatic' }[r.verificationMode] || '-') },
  ]
  const attCols = [
    { key: 'date', header: 'Date', render: (r) => fmtDate(r.date) },
    { key: 'in', header: 'Check-in', className: 'num', render: (r) => fmtTime(r.checkInAt) },
    { key: 'out', header: 'Check-out', className: 'num', render: (r) => (r.checkOutAt ? fmtTime(r.checkOutAt) : '-') },
  ]

  return (
    <>
      <PageHead title={m ? m.fullName : 'Member'} subtitle={m ? `${m.memberCode} · registered ${fmtDate(m.registeredAt)}` : undefined}>
        {m && <>
          <Link className="btn" to={`/members/${id}/edit`}>Edit</Link>
          <Link className="btn" to={`/collect-payment?memberId=${id}`}>Collect payment</Link>
          <button className="btn btn-primary" onClick={() => setAssign(true)}>Assign membership</button>
        </>}
      </PageHead>

      <AsyncState loading={member.loading && !m} error={member.error} onRetry={member.reload} rows={5}>
        {m && (
          <section className="card section" aria-labelledby="details-h">
            <div className="card-title">
              <h2 id="details-h">Details</h2>
              <div className="row"><StatusBadge value={m.status} />
                {isOwner && (
                  <>
                    <label className="sr-only" htmlFor="status-sel">Change member status</label>
                    <select id="status-sel" className="select select-sm" value="" onChange={(e) => e.target.value && setPendingStatus(e.target.value)}>
                      <option value="">Change status...</option>
                      {['ACTIVE', 'INACTIVE', 'SUSPENDED'].filter((s) => s !== m.status).map((s) => <option key={s} value={s}>{s.charAt(0) + s.slice(1).toLowerCase()}</option>)}
                    </select>
                  </>)}
              </div>
            </div>
            <dl className="details">
              <Detail label="Phone" value={m.phone} />
              <Detail label="Email" value={m.email} />
              <Detail label="Date of birth" value={m.dateOfBirth && fmtDate(m.dateOfBirth)} />
              <Detail label="Gender" value={m.gender} />
              <Detail label="Emergency contact" value={m.emergencyContact} />
              <Detail label="Address" value={m.address} />
              <Detail label="Current membership" value={m.currentMembershipStatus ? `${m.currentMembershipStatus.replaceAll('_', ' ')} until ${fmtDate(m.currentMembershipEnd)}` : 'None'} />
              <Detail label="Personal trainer" value={m.trainerId ? 'Assigned' : m.personalTrainerRequired ? 'Requested (not assigned yet)' : 'Not needed'} />
              <Detail label="Notes" value={m.notes} />
            </dl>
          </section>
        )}
      </AsyncState>

      <section className="section" aria-labelledby="ms-h"><h2 id="ms-h" className="section-title">Membership history</h2>
        <DataTable columns={msCols} rows={memberships.data} loading={memberships.loading} error={memberships.error} onRetry={memberships.reload}
          emptyTitle="No memberships yet" emptyText="Assign a plan to get this member started." caption="Membership history" /></section>
      <section className="section" aria-labelledby="pay-h"><h2 id="pay-h" className="section-title">Payment history</h2>
        <DataTable columns={payCols} rows={payments.data?.content} loading={payments.loading} error={payments.error} onRetry={payments.reload}
          emptyTitle="No payments yet" caption="Payment history" /></section>
      <section className="section" aria-labelledby="att-h"><h2 id="att-h" className="section-title">Attendance history</h2>
        <DataTable columns={attCols} rows={attendance.data} loading={attendance.loading} error={attendance.error} onRetry={attendance.reload}
          emptyTitle="No attendance recorded" caption="Attendance history" /></section>

      {assign && <AssignMembershipModal member={m} onClose={() => setAssign(false)} onDone={refreshAll} />}
      {renew && <RenewModal membership={renew} onClose={() => setRenew(null)} onDone={refreshAll} />}
      {pendingStatus && <Confirm title="Change member status" danger={pendingStatus !== 'ACTIVE'} busy={busy}
        text={`Mark ${m.fullName} as ${pendingStatus.toLowerCase()}? ${pendingStatus !== 'ACTIVE' ? 'They may no longer be able to check in.' : ''}`}
        confirmLabel="Change status" onConfirm={changeStatus} onClose={() => setPendingStatus(null)} />}
    </>
  )
}
