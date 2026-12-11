import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { AsyncState, ErrorBox, PageHead, SkeletonRows, StatCard } from '../../components/common/ui'
import ExpiringList from '../../components/common/ExpiringList'
import useFetch from '../../hooks/useFetch'
import { dashboardApi, membershipsApi, reportsApi } from '../../services/endpoints'
import { CHART } from '../../utils/chart'
import { inr, monthLabel } from '../../utils/format'

const CARDS = [
  ['totalMembers', 'Total members'],
  ['activeMembers', 'Active members'],
  ['inactiveMembers', 'Inactive members'],
  ['expiredMemberships', 'Expired memberships'],
  ['todaysAttendance', "Today's attendance"],
  ['monthlyRevenue', 'Monthly revenue', true],
  ['totalRevenue', 'Total revenue', true],
  ['pendingPayments', 'Pending payments', true],
  ['expiringSoon', 'Expiring soon'],
  ['totalStaff', 'Total staff'],
  ['newRegistrations', 'New registrations'],
]

export function RevenueChart({ rows }) {
  const data = (rows || []).map((r) => ({ ...r, label: monthLabel(r.month) }))
  return (
    <div className="chart" role="img" aria-label="Bar chart of revenue per month">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
          <CartesianGrid stroke={CHART.grid} vertical={false} />
          <XAxis dataKey="label" tick={{ fill: CHART.text, fontSize: 12 }} axisLine={false} tickLine={false} />
          <YAxis tick={{ fill: CHART.text, fontSize: 12 }} axisLine={false} tickLine={false} width={56}
            tickFormatter={(v) => (v >= 1000 ? `${Math.round(v / 1000)}k` : v)} />
          <Tooltip formatter={(v) => [inr(v), 'Revenue']} cursor={{ fill: '#E6F4F1' }} />
          <Bar dataKey="revenue" fill={CHART.primary} radius={[6, 6, 0, 0]} maxBarSize={44} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}

export default function OwnerDashboard() {
  const stats = useFetch(() => dashboardApi.owner())
  const revenue = useFetch(() => reportsApi.monthly(6))
  const expiring = useFetch(() => membershipsApi.expiring(7))
  const reloadAll = () => { stats.reload(); revenue.reload(); expiring.reload() }

  return (
    <>
      <PageHead title="Owner dashboard" subtitle="A live snapshot of your gym.">
        <button className="btn" onClick={reloadAll}>Refresh</button>
      </PageHead>
      {stats.error && <ErrorBox message={stats.error} onRetry={stats.reload} />}
      <div className="grid grid-stats section" aria-busy={stats.loading}>
        {CARDS.map(([key, label, money]) => (
          stats.loading && !stats.data
            ? <div className="card" key={key}><SkeletonRows rows={2} /></div>
            : <StatCard key={key} label={label} value={stats.data ? (money ? inr(stats.data[key]) : Number(stats.data[key] ?? 0).toLocaleString('en-IN')) : '-'} />
        ))}
      </div>
      <div className="grid grid-dash">
        <section className="card" aria-labelledby="rev-h">
          <div className="card-title"><h2 id="rev-h">Revenue, last 6 months</h2></div>
          <AsyncState loading={revenue.loading && !revenue.data} error={revenue.error} onRetry={revenue.reload}
            empty={!!revenue.data && !revenue.data.length} emptyTitle="No revenue yet" emptyText="Payments will show up here.">
            <RevenueChart rows={revenue.data} />
          </AsyncState>
        </section>
        <ExpiringList state={expiring} />
      </div>
    </>
  )
}
