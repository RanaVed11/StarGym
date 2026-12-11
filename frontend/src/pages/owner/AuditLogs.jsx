import { useState } from 'react'
import { PageHead, Pager } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import useFetch from '../../hooks/useFetch'
import { auditApi } from '../../services/endpoints'
import { fmtDateTime } from '../../utils/format'

export default function AuditLogs() {
  const [page, setPage] = useState(0)
  const { data, loading, error, reload } = useFetch(() => auditApi.list({ page, size: 20 }), [page])
  const cols = [
    { key: 'createdAt', header: 'When', render: (l) => fmtDateTime(l.createdAt) },
    { key: 'username', header: 'User', render: (l) => (<><span className="cell-main">{l.username}</span> <span className="badge">{l.role}</span></>) },
    { key: 'action', header: 'Action' },
    { key: 'entity', header: 'Entity', render: (l) => `${l.entity}${l.entityId != null ? ` #${l.entityId}` : ''}` },
    { key: 'details', header: 'Details' },
  ]
  return (
    <>
      <PageHead title="Audit logs" subtitle="Who did what, and when." />
      <DataTable columns={cols} rows={data?.content} loading={loading} error={error} onRetry={reload} caption="Audit logs" emptyTitle="No audit entries yet" />
      <Pager data={data} onPage={setPage} />
    </>
  )
}
