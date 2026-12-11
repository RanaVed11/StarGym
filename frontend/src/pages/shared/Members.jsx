import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { PageHead, Pager, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import useFetch, { useDebounced } from '../../hooks/useFetch'
import { membersApi } from '../../services/endpoints'
import { fmtDate } from '../../utils/format'

const SIZE = 10

export default function Members() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') || ''
  const [text, setText] = useState(q)
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const debounced = useDebounced(text)

  useEffect(() => { setText(q) }, [q])
  useEffect(() => {
    if (debounced.trim() !== q) {
      setParams(debounced.trim() ? { q: debounced.trim() } : {}, { replace: true })
    }
  }, [debounced]) // eslint-disable-line react-hooks/exhaustive-deps
  useEffect(() => { setPage(0) }, [q, status])

  const { data, loading, error, reload } = useFetch(
    () => membersApi.list({ q: q || undefined, status: status || undefined, page, size: SIZE }),
    [q, status, page],
  )

  const columns = [
    { key: 'memberCode', header: 'Code', className: 'num' },
    { key: 'fullName', header: 'Member', render: (m) => (<><Link to={`/members/${m.id}`} className="cell-main">{m.fullName}</Link><div className="cell-sub">{m.email || ''}</div></>) },
    { key: 'phone', header: 'Phone', className: 'num' },
    { key: 'status', header: 'Status', render: (m) => <StatusBadge value={m.status} /> },
    { key: 'ms', header: 'Membership', render: (m) => m.currentMembershipStatus
      ? (<><StatusBadge value={m.currentMembershipStatus} /><div className="cell-sub">Ends {fmtDate(m.currentMembershipEnd)}</div></>)
      : <span className="muted">None</span> },
    { key: 'actions', header: <span className="sr-only">Actions</span>, render: (m) => (
      <div className="actions"><Link className="btn btn-sm" to={`/members/${m.id}`}>View</Link><Link className="btn btn-sm" to={`/members/${m.id}/edit`}>Edit</Link></div>) },
  ]

  return (
    <>
      <PageHead title="Members" subtitle="Search, filter and manage gym members.">
        <Link className="btn btn-primary" to="/members/new">Register member</Link>
      </PageHead>
      <div className="toolbar">
        <label className="sr-only" htmlFor="m-search">Search members</label>
        <input id="m-search" className="input" type="search" placeholder="Name, phone or member code" value={text} onChange={(e) => setText(e.target.value)} />
        <label className="sr-only" htmlFor="m-status">Filter by status</label>
        <select id="m-status" className="select" value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
          <option value="SUSPENDED">Suspended</option>
        </select>
      </div>
      <DataTable columns={columns} rows={data?.content} loading={loading} error={error} onRetry={reload} caption="Members"
        emptyTitle="No members found" emptyText={q || status ? 'Try a different search or filter.' : 'Register your first member to get started.'} />
      <Pager data={data} onPage={setPage} />
    </>
  )
}
