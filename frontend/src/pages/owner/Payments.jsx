import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Modal from '../../components/common/Modal'
import Receipt from '../../components/common/Receipt'
import { Field, PageHead, Pager, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import useFetch from '../../hooks/useFetch'
import ReceiptPdfButton from '../../components/common/ReceiptPdfButton'
import { paymentsApi, settingsApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors, fmtDateTime, inr } from '../../utils/format'

function RefundModal({ payment, onClose, onDone }) {
  const [busy, setBusy] = useState(false)
  const { register, handleSubmit, setError, formState: { errors } } = useForm({ defaultValues: { amount: String(payment.amount), reason: '' } })
  const onSubmit = async (v) => {
    setBusy(true)
    try {
      const { data } = await paymentsApi.refund(payment.id, clean({ amount: Number(v.amount), reason: v.reason }))
      toast.success(`Refund recorded (${data.receiptNo})`)
      onDone(); onClose()
    } catch (e) {
      Object.entries(fieldErrors(e)).forEach(([k, m]) => setError(k, { message: m }))
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }
  return (
    <Modal title="Refund payment" onClose={onClose} footer={
      <><button className="btn" type="button" onClick={onClose} disabled={busy}>Cancel</button>
        <button className="btn btn-danger" type="submit" form="refund-form" disabled={busy}>{busy ? 'Refunding...' : 'Issue refund'}</button></>}>
      <form id="refund-form" className="stack" onSubmit={handleSubmit(onSubmit)} noValidate>
        <p>Refund against receipt <strong className="num">{payment.receiptNo}</strong> ({payment.memberName}, {inr(payment.amount)}). This cannot be undone.</p>
        <Field label="Refund amount (INR)" htmlFor="rf-amt" error={errors.amount?.message}>
          <input id="rf-amt" type="number" step="0.01" className="input num" aria-invalid={!!errors.amount}
            {...register('amount', { required: 'Enter an amount', validate: (x) => (Number(x) > 0 && Number(x) <= payment.amount) || `Enter an amount between 0 and ${payment.amount}` })} />
        </Field>
        <Field label="Reason *" htmlFor="rf-reason" error={errors.reason?.message}>
          <textarea id="rf-reason" className="textarea" aria-invalid={!!errors.reason} {...register('reason', { required: 'A reason is required' })} />
        </Field>
      </form>
    </Modal>
  )
}

export default function Payments() {
  const [page, setPage] = useState(0)
  const { data, loading, error, reload } = useFetch(() => paymentsApi.list({ page, size: 10 }), [page])
  const settings = useFetch(() => settingsApi.get())
  const [refund, setRefund] = useState(null)
  const [receipt, setReceipt] = useState(null)

  const cols = [
    { key: 'receiptNo', header: 'Receipt', className: 'num' },
    { key: 'paidAt', header: 'Date', render: (p) => fmtDateTime(p.paidAt) },
    { key: 'memberName', header: 'Member', render: (p) => <Link className="cell-main" to={`/members/${p.memberId}`}>{p.memberName}</Link> },
    { key: 'type', header: 'Type', render: (p) => <StatusBadge value={p.type} /> },
    { key: 'method', header: 'Method' },
    { key: 'amount', header: 'Amount', align: 'right', className: 'num', render: (p) => (p.type === 'REFUND' ? `-${inr(p.amount)}` : inr(p.amount)) },
    { key: 'collectedBy', header: 'By' },
    { key: 'v', header: 'Verification', render: (p) => ({ CASH_CONFIRMED: 'Cash confirmed', MANUAL: 'Manually verified', AUTOMATIC: 'Auto-verified' }[p.verificationMode] || '-') },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (p) => (
      <div className="actions"><button className="btn btn-sm" onClick={() => setReceipt(p)}>Receipt</button>
        <ReceiptPdfButton paymentId={p.id} fetcher={paymentsApi.receiptPdf} label="PDF" />
        {p.type === 'PAYMENT' && <button className="btn btn-sm btn-danger-outline" onClick={() => setRefund(p)}>Refund</button>}</div>) },
  ]

  return (
    <>
      <PageHead title="Payments" subtitle="All payments and refunds." />
      <DataTable columns={cols} rows={data?.content} loading={loading} error={error} onRetry={reload} caption="Payments"
        emptyTitle="No payments yet" emptyText="Payments appear here once collected." />
      <Pager data={data} onPage={setPage} />
      {refund && <RefundModal payment={refund} onClose={() => setRefund(null)} onDone={reload} />}
      {receipt && <Modal title="Receipt" onClose={() => setReceipt(null)} footer={
        <><button className="btn" onClick={() => setReceipt(null)}>Close</button><button className="btn btn-primary" onClick={() => window.print()}>Print</button></>}>
        <Receipt payment={receipt} gymName={settings.data?.gymName} /></Modal>}
    </>
  )
}
