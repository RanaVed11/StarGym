import { Link } from 'react-router-dom'
import { AsyncState, ErrorBox, PageHead, SkeletonRows, StatCard } from '../../components/common/ui'
import ExpiringList from '../../components/common/ExpiringList'
import useFetch from '../../hooks/useFetch'
import { dashboardApi, membershipsApi } from '../../services/endpoints'
import { inr } from '../../utils/format'

const CARDS = [
  ['todaysCheckIns', "Today's check-ins"],
  ['currentOccupancy', 'Currently inside'],
  ['activeMembers', 'Active members'],
  ['newMembersToday', 'New members today'],
  ['expiringSoon', 'Expiring soon'],
  ['pendingPayments', 'Pending payments', true],
]

export default function StaffDashboard() {
  const stats = useFetch(() => dashboardApi.staff())
  const expiring = useFetch(() => membershipsApi.expiring(7))
  const pending = useFetch(() => membershipsApi.pending())

  return (
    <>
      <PageHead title="Front desk" subtitle="Today at a glance.">
        <Link className="btn" to="/members/new">Register member</Link>
        <Link className="btn btn-primary" to="/check-in">Check-in</Link>
      </PageHead>
      {stats.error && <ErrorBox message={stats.error} onRetry={stats.reload} />}
      <div className="grid grid-stats section" aria-busy={stats.loading}>
        {CARDS.map(([key, label, money]) => (
          stats.loading && !stats.data
            ? <div className="card" key={key}><SkeletonRows rows={2} /></div>
            : <StatCard key={key} label={label} value={stats.data ? (money ? inr(stats.data[key]) : Number(stats.data[key] ?? 0).toLocaleString('en-IN')) : '-'} />
        ))}
      </div>
      <div className="grid grid-2">
        <ExpiringList state={expiring} showRenew />
        <section className="card" aria-labelledby="pend-h">
          <div className="card-title"><h2 id="pend-h">Pending payments</h2></div>
          <AsyncState loading={pending.loading && !pending.data} error={pending.error} onRetry={pending.reload}
            empty={!!pending.data && !pending.data.length} emptyTitle="All paid up" emptyText="No memberships have a pending amount." rows={4}>
            <ul className="list">
              {pending.data?.slice(0, 8).map((m) => (
                <li key={m.id}>
                  <div><Link className="cell-main" to={`/members/${m.memberId}`}>{m.memberName}</Link><div className="cell-sub">{m.planName}</div></div>
                  <div className="row"><span className="num cell-main">{inr(m.pendingAmount)}</span>
                    <Link className="btn btn-sm" to={`/collect-payment?memberId=${m.memberId}&membershipId=${m.id}`}>Collect</Link></div>
                </li>
              ))}
            </ul>
          </AsyncState>
        </section>
      </div>
    </>
  )
}
