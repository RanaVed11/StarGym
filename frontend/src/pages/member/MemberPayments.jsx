import { useOutletContext } from 'react-router-dom'
import ReceiptPdfButton from '../../components/common/ReceiptPdfButton'
import { PageHead, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import { meApi } from '../../services/endpoints'
import { fmtDateTime, inr } from '../../utils/format'

const VERIFY = { CASH_CONFIRMED: 'Cash confirmed', MANUAL: 'Verified by staff', AUTOMATIC: 'Auto-verified' }

export default function MemberPayments() {
  const dash = useOutletContext()
  const cols = [
    { key: 'receiptNo', header: 'Receipt', className: 'num' },
    { key: 'paidAt', header: 'Date', render: (p) => fmtDateTime(p.paidAt) },
    { key: 'type', header: 'Type', render: (p) => <StatusBadge value={p.type} /> },
    { key: 'method', header: 'Method' },
    { key: 'v', header: 'Verification', render: (p) => VERIFY[p.verificationMode] || '-' },
    { key: 'amount', header: 'Amount', align: 'right', className: 'num', render: (p) => (p.type === 'REFUND' ? `-${inr(p.amount)}` : inr(p.amount)) },
    { key: 'a', header: <span className="sr-only">Receipt</span>, render: (p) => <ReceiptPdfButton paymentId={p.id} fetcher={meApi.receiptPdf} /> },
  ]
  return (
    <>
      <PageHead title="Payments & receipts" subtitle="Every confirmed payment with its PDF receipt." />
      <DataTable columns={cols} rows={dash.data?.payments} loading={dash.loading && !dash.data} error={dash.error} onRetry={dash.reload}
        caption="My payments" emptyTitle="No payments yet" emptyText="Confirmed payments appear here." />
    </>
  )
}
