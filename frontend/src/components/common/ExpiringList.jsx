import { Link } from 'react-router-dom'
import { AsyncState } from './ui'
import { daysUntil, fmtDate } from '../../utils/format'

export default function ExpiringList({ state, showRenew }) {
  const { data, loading, error, reload } = state
  return (
    <section className="card" aria-labelledby="exp-h">
      <div className="card-title"><h2 id="exp-h">Expiring soon</h2><span className="muted">Next 7 days</span></div>
      <AsyncState loading={loading && !data} error={error} onRetry={reload} empty={!!data && !data.length}
        emptyTitle="No memberships expiring" emptyText="Nothing ends in the next 7 days." rows={4}>
        <ul className="list">
          {data?.map((m) => {
            const d = daysUntil(m.endDate)
            return (
              <li key={m.id}>
                <div>
                  <Link className="cell-main" to={`/members/${m.memberId}`}>{m.memberName}</Link>
                  <div className="cell-sub">{m.planName} · ends {fmtDate(m.endDate)}</div>
                </div>
                <div className="row">
                  <span className={`badge ${d <= 2 ? 'badge-error' : 'badge-warning'}`}>{d <= 0 ? 'Today' : `${d} day${d === 1 ? '' : 's'}`}</span>
                  {showRenew && <Link className="btn btn-sm" to={`/renewals?memberId=${m.memberId}`}>Renew</Link>}
                </div>
              </li>
            )
          })}
        </ul>
      </AsyncState>
    </section>
  )
}
