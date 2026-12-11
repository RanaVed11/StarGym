import { Link, useOutletContext } from 'react-router-dom'
import toast from 'react-hot-toast'
import PayPanel from '../../components/member/PayPanel'
import { AsyncState, PageHead, StatCard, StatusBadge } from '../../components/common/ui'
import { meApi } from '../../services/endpoints'
import { daysUntil, errMsg, fmtDate, inr } from '../../utils/format'

const Detail = ({ label, value }) => (<div><dt>{label}</dt><dd>{value || '-'}</dd></div>)

export default function MemberHome() {
  const dash = useOutletContext()
  const d = dash.data
  const ms = d?.currentMembership
  const left = ms ? daysUntil(ms.endDate) : null

  const requestTrainer = async () => {
    try { await meApi.requestTrainer(); toast.success('Request sent'); dash.reload() } catch (e) { toast.error(errMsg(e)) }
  }

  return (
    <AsyncState loading={dash.loading && !d} error={dash.error} onRetry={dash.reload} rows={6}>
      {d && (
        <>
          <PageHead title={`Hello, ${d.profile.fullName}`} subtitle={`Your Member ID is ${d.profile.memberCode}`} />

          <div className="grid grid-4">
            <StatCard label="Member ID" value={d.profile.memberCode} />
            <StatCard label="Membership" value={ms ? ms.status.replaceAll('_', ' ') : 'None yet'} note={ms?.planName} />
            <StatCard label="Expiry date" value={ms ? fmtDate(ms.endDate) : '-'}
              note={ms && ms.status === 'ACTIVE' ? (left >= 0 ? `${left} day${left === 1 ? '' : 's'} left` : 'Expired') : undefined} />
            <StatCard label="Pending balance" value={ms ? inr(ms.pendingAmount) : '-'} />
          </div>

          {!ms && (
            <div className="card stack"><h2>Choose a plan to get started</h2>
              <p>You are registered. Pick a membership plan, then pay in cash or by UPI QR.</p>
              <div><Link className="btn btn-primary" to="/member/plans">See plans</Link></div></div>
          )}
          {ms?.status === 'PENDING_PAYMENT' && <PayPanel membership={ms} dash={d} onChanged={dash.reload} />}
          {ms && ms.status !== 'PENDING_PAYMENT' && (ms.status === 'EXPIRED' || (left !== null && left <= 7)) && (
            <div className="alert alert-warning row"><span>{ms.status === 'EXPIRED' ? 'Your membership has expired.' : `Your membership ends in ${left} day${left === 1 ? '' : 's'}.`}</span>
              <Link className="btn btn-sm btn-primary" to="/member/plans">Renew</Link></div>
          )}

          <div className="grid grid-2">
            <section className="card section" aria-labelledby="prof-h">
              <h2 id="prof-h">Profile</h2>
              <dl className="details">
                <Detail label="Name" value={d.profile.fullName} />
                <Detail label="Email" value={d.profile.email} />
                <Detail label="Phone" value={d.profile.phone} />
                <Detail label="Date of birth" value={d.profile.dateOfBirth && fmtDate(d.profile.dateOfBirth)} />
                <Detail label="Gender" value={d.profile.gender} />
                <Detail label="Emergency contact" value={d.profile.emergencyContact} />
                <Detail label="Address" value={d.profile.address} />
                <Detail label="Registered" value={fmtDate(d.profile.registeredAt)} />
              </dl>
            </section>

            <section className="card section stack" aria-labelledby="ms-h">
              <h2 id="ms-h">Membership details</h2>
              {ms ? (
                <dl className="details">
                  <Detail label="Plan" value={ms.planName} />
                  <Detail label="Status" value={<StatusBadge value={ms.status} />} />
                  <Detail label="Start date" value={fmtDate(ms.startDate)} />
                  <Detail label="Expiry date" value={fmtDate(ms.endDate)} />
                  <Detail label="Total" value={inr(ms.finalAmount)} />
                  <Detail label="Paid" value={inr(ms.paidAmount)} />
                  <Detail label="Payment" value={<StatusBadge value={ms.paymentStatus} />} />
                </dl>
              ) : <p className="muted">No membership yet.</p>}
              <h3>Personal trainer</h3>
              {d.profile.trainer ? (
                <p>Assigned: <strong>{d.profile.trainer.fullName}</strong>{d.profile.trainer.phone ? ` (${d.profile.trainer.phone})` : ''}{d.profile.trainer.specialization ? ` · ${d.profile.trainer.specialization}` : ''}</p>
              ) : d.profile.personalTrainerRequired ? (
                <p>Requested. The gym will assign a trainer soon.</p>
              ) : (
                <div className="row"><span className="muted">You have not asked for a trainer.</span><button className="btn btn-sm" onClick={requestTrainer}>Request a trainer</button></div>
              )}
            </section>
          </div>
        </>
      )}
    </AsyncState>
  )
}
