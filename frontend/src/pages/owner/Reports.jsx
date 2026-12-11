import { useState } from 'react'
import { Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import toast from 'react-hot-toast'
import { AsyncState, ErrorBox, PageHead, StatCard } from '../../components/common/ui'
import useFetch from '../../hooks/useFetch'
import { reportsApi } from '../../services/endpoints'
import { CHART } from '../../utils/chart'
import { downloadBlob, inr, todayISO } from '../../utils/format'
import { RevenueChart } from './OwnerDashboard'

const monthStart = () => todayISO().slice(0, 8) + '01'

export default function Reports() {
  const [months, setMonths] = useState(6)
  const [from, setFrom] = useState(monthStart())
  const [to, setTo] = useState(todayISO())
  const [exporting, setExporting] = useState(false)
  const rangeOk = from && to && from <= to

  const monthly = useFetch(() => reportsApi.monthly(months), [months])
  const summary = useFetch(() => (rangeOk ? reportsApi.summary({ from, to }) : Promise.resolve({ data: null })), [from, to])
  const methods = useFetch(() => reportsApi.methods())
  const plans = useFetch(() => reportsApi.plans())

  const exportCsv = async () => {
    setExporting(true)
    try {
      const { data } = await reportsApi.exportCsv({ from, to })
      downloadBlob(data, `payments_${from}_to_${to}.csv`)
      toast.success('CSV downloaded')
    } catch { toast.error('Could not export payments. Please try again.') } finally { setExporting(false) }
  }

  return (
    <>
      <PageHead title="Reports & analytics" subtitle="Revenue, profit and distribution insights." />

      <section className="card section" aria-labelledby="sum-h">
        <div className="card-title"><h2 id="sum-h">Summary</h2></div>
        <div className="toolbar">
          <div className="field"><label htmlFor="r-from">From</label><input id="r-from" type="date" className="input" value={from} max={to} onChange={(e) => setFrom(e.target.value)} /></div>
          <div className="field"><label htmlFor="r-to">To</label><input id="r-to" type="date" className="input" value={to} min={from} onChange={(e) => setTo(e.target.value)} /></div>
          <button className="btn align-end" onClick={exportCsv} disabled={exporting || !rangeOk}>{exporting ? 'Exporting...' : 'Export payments CSV'}</button>
        </div>
        {!rangeOk && <ErrorBox message="Choose a valid date range (From must not be after To)." />}
        {rangeOk && summary.error && <ErrorBox message={summary.error} onRetry={summary.reload} />}
        {rangeOk && !summary.error && (
          <div className="grid grid-stats">
            <StatCard label="Revenue" value={summary.data ? inr(summary.data.revenue) : '...'} />
            <StatCard label="Expenses" value={summary.data ? inr(summary.data.expenses) : '...'} />
            <StatCard label="Net profit" value={summary.data ? inr(summary.data.netProfit) : '...'} />
          </div>
        )}
      </section>

      <section className="card section" aria-labelledby="mr-h">
        <div className="card-title"><h2 id="mr-h">Monthly revenue</h2>
          <div><label className="sr-only" htmlFor="r-months">Months to show</label>
            <select id="r-months" className="select select-sm" value={months} onChange={(e) => setMonths(Number(e.target.value))}>
              {[3, 6, 12].map((m) => <option key={m} value={m}>Last {m} months</option>)}</select></div>
        </div>
        <AsyncState loading={monthly.loading && !monthly.data} error={monthly.error} onRetry={monthly.reload} empty={!!monthly.data && !monthly.data.length} emptyTitle="No revenue data">
          <RevenueChart rows={monthly.data} />
        </AsyncState>
      </section>

      <div className="grid grid-2">
        <section className="card" aria-labelledby="pm-h">
          <div className="card-title"><h2 id="pm-h">Payment methods</h2></div>
          <AsyncState loading={methods.loading && !methods.data} error={methods.error} onRetry={methods.reload} empty={!!methods.data && !methods.data.length} emptyTitle="No payments yet">
            <div className="chart" role="img" aria-label="Revenue by payment method">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={methods.data || []} layout="vertical" margin={{ left: 8, right: 16 }}>
                  <CartesianGrid stroke={CHART.grid} horizontal={false} />
                  <XAxis type="number" tick={{ fill: CHART.text, fontSize: 12 }} axisLine={false} tickLine={false} />
                  <YAxis type="category" dataKey="method" tick={{ fill: CHART.text, fontSize: 12 }} axisLine={false} tickLine={false} width={64} />
                  <Tooltip formatter={(v) => [inr(v), 'Total']} cursor={{ fill: '#E6F4F1' }} />
                  <Bar dataKey="total" fill={CHART.primary} radius={[0, 6, 6, 0]} maxBarSize={28} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </AsyncState>
        </section>
        <section className="card" aria-labelledby="pd-h">
          <div className="card-title"><h2 id="pd-h">Plan distribution</h2></div>
          <AsyncState loading={plans.loading && !plans.data} error={plans.error} onRetry={plans.reload} empty={!!plans.data && !plans.data.length} emptyTitle="No memberships yet">
            <div className="chart" role="img" aria-label="Members per plan">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={plans.data || []} dataKey="count" nameKey="plan" innerRadius={55} outerRadius={95} paddingAngle={2}>
                    {(plans.data || []).map((_, i) => <Cell key={i} fill={CHART.series[i % CHART.series.length]} />)}
                  </Pie>
                  <Tooltip formatter={(v, n) => [v, n]} />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            </div>
          </AsyncState>
        </section>
      </div>
    </>
  )
}
