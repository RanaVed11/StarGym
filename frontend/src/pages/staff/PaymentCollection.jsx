import { useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import { AsyncState, Field, PageHead, Spinner } from '../../components/common/ui'
import MemberPicker from '../../components/common/MemberPicker'
import Receipt from '../../components/common/Receipt'
import useFetch from '../../hooks/useFetch'
import ReceiptPdfButton from '../../components/common/ReceiptPdfButton'
import { membersApi, paymentsApi, settingsApi } from '../../services/endpoints'
import { clean, errMsg, fmtDate, inr, uuid } from '../../utils/format'

function UpiQr({ settings }) {
  const [url, setUrl] = useState(null)
  const [state, setState] = useState('loading')
  useEffect(() => {
    if (!settings?.hasUpiQr) { setState('none'); return undefined }
    let objectUrl
    let alive = true
    settingsApi.qr().then(({ data }) => {
      if (!alive) return
      objectUrl = URL.createObjectURL(data)
      setUrl(objectUrl); setState('ok')
    }).catch(() => alive && setState('error'))
    return () => { alive = false; if (objectUrl) URL.revokeObjectURL(objectUrl) }
  }, [settings?.hasUpiQr])

  return (
    <div className="qr-box">
      {state === 'loading' && <Spinner label="Loading QR" />}
      {state === 'ok' && <img className="qr-img" src={url} alt="Gym UPI QR code" />}
      {state === 'none' && <div className="alert alert-warning">No UPI QR has been uploaded. Ask the owner to add it in Settings.</div>}
      {state === 'error' && <div className="alert alert-error" role="alert">Could not load the UPI QR.</div>}
      {settings?.upiId && <p className="muted">UPI ID: <strong>{settings.upiId}</strong></p>}
    </div>
  )
}

function PayForm({ membership, settings, onPaid }) {
  const keyRef = useRef(uuid())
  const [busy, setBusy] = useState(false)
  const { register, handleSubmit, watch, setError, formState: { errors } } = useForm({
    defaultValues: { amount: String(membership.pendingAmount), method: 'CASH', transactionReference: '', notes: '', verified: false },
  })
  const method = watch('method')

  const onSubmit = async (v) => {
    setBusy(true)
    try {
      const body = clean({
        membershipId: membership.id, amount: Number(v.amount), method: v.method,
        transactionReference: v.transactionReference,
        notes: v.notes, idempotencyKey: keyRef.current,
      })
      const { data } = await paymentsApi.collect(body)
      keyRef.current = uuid()
      toast.success(`Payment recorded. Receipt ${data.receiptNo}`)
      onPaid(data)
    } catch (e) {
      const fe = e?.response?.data?.fieldErrors || {}
      Object.entries(fe).forEach(([k, m]) => setError(k, { message: m }))
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }

  return (
    <form className="stack" onSubmit={handleSubmit(onSubmit)} noValidate>
      <div className="form-grid">
        <Field label="Amount (INR)" htmlFor="pc-amount" error={errors.amount?.message} hint={`Pending: ${inr(membership.pendingAmount)}`}>
          <input id="pc-amount" type="number" step="0.01" className="input num" aria-invalid={!!errors.amount}
            {...register('amount', {
              required: 'Enter an amount',
              validate: (x) => (Number(x) > 0 ? (Number(x) <= membership.pendingAmount || 'Cannot exceed the pending amount') : 'Amount must be greater than 0'),
            })} />
        </Field>
        <Field label="Payment method" htmlFor="pc-method">
          <select id="pc-method" className="select" {...register('method')}>
            <option value="CASH">Cash</option><option value="UPI">UPI</option><option value="CARD">Card</option><option value="OTHER">Other</option>
          </select>
        </Field>
        <Field label={method === 'UPI' ? 'UPI transaction reference *' : 'Reference (optional)'} htmlFor="pc-ref" error={errors.transactionReference?.message} full>
          <input id="pc-ref" className="input" aria-invalid={!!errors.transactionReference}
            {...register('transactionReference', { validate: (x) => method !== 'UPI' || x.trim() !== '' || 'UPI reference is required' })} />
        </Field>
        <Field label="Notes (optional)" htmlFor="pc-notes" full><input id="pc-notes" className="input" {...register('notes')} /></Field>
      </div>

      {method === 'UPI' && (
        <div className="upi-panel">
          <p>Ask the member to scan this QR and pay <strong className="num">{inr(watch('amount') || 0)}</strong>. Scanning is not proof: check the money in the gym's account first.</p>
          <UpiQr settings={settings} />
        </div>
      )}
      <div className="field">
        <label className="check">
          <input type="checkbox" aria-invalid={!!errors.verified}
            {...register('verified', { validate: (x) => x === true || (method === 'CASH' ? 'Confirm that you received the cash' : 'Confirm that you verified the payment') })} />
          <span>{method === 'CASH' ? 'I received this cash from the member' : "I verified this payment in the gym's bank/UPI app"}</span>
        </label>
        {errors.verified && <span className="error" role="alert">{errors.verified.message}</span>}
      </div>
      <div className="form-actions"><button className="btn btn-primary" type="submit" disabled={busy}>{busy ? 'Recording...' : 'Record payment'}</button></div>
    </form>
  )
}

export default function PaymentCollection() {
  const [params] = useSearchParams()
  const preId = params.get('memberId')
  const preMs = params.get('membershipId')
  const [member, setMember] = useState(null)
  const [msId, setMsId] = useState(preMs || '')
  const [receipt, setReceipt] = useState(null)
  const settings = useFetch(() => settingsApi.get())
  const list = useFetch(() => (member ? membersApi.memberships(member.id) : Promise.resolve({ data: [] })), [member?.id])

  useEffect(() => {
    if (preId) membersApi.get(preId).then(({ data }) => setMember(data)).catch(() => {})
  }, [preId])

  const payable = (list.data || []).filter((m) => m.pendingAmount > 0 && m.status !== 'CANCELLED')
  const selected = payable.find((m) => String(m.id) === String(msId))
  const changeMember = (m) => { setMember(m); setMsId(''); setReceipt(null) }

  const done = (p) => { setReceipt(p); list.reload() }

  return (
    <>
      <PageHead title="Payment collection" subtitle="Record a payment against a membership with a pending amount." />
      {receipt ? (
        <section className="card receipt-card" aria-label="Receipt">
          <div className="alert alert-success" role="status">Payment recorded successfully. Receipt no. <strong className="num">{receipt.receiptNo}</strong></div>
          <Receipt payment={receipt} gymName={settings.data?.gymName} />
          <div className="form-actions no-print">
            <button className="btn" onClick={() => { setReceipt(null); setMsId('') }}>New payment</button>
            <ReceiptPdfButton paymentId={receipt.id} fetcher={paymentsApi.receiptPdf} label="PDF receipt" className="btn" />
            <button className="btn btn-primary" onClick={() => window.print()}>Print receipt</button>
          </div>
        </section>
      ) : (
        <div className="card stack">
          <MemberPicker value={member} onChange={changeMember} autoFocus />
          {member && (
            <AsyncState loading={list.loading} error={list.error} onRetry={list.reload} empty={!payable.length}
              emptyTitle="Nothing pending" emptyText={`${member.fullName} has no memberships with a pending amount.`} rows={3}>
              <Field label="Membership with pending amount" htmlFor="pc-ms">
                <select id="pc-ms" className="select" value={msId} onChange={(e) => setMsId(e.target.value)}>
                  <option value="">Select a membership</option>
                  {payable.map((m) => <option key={m.id} value={m.id}>{m.planName} ({fmtDate(m.startDate)} to {fmtDate(m.endDate)}) - pending {inr(m.pendingAmount)}</option>)}
                </select>
              </Field>
            </AsyncState>
          )}
          {selected && (
            <>
              <dl className="details compact">
                <div><dt>Total</dt><dd className="num">{inr(selected.finalAmount)}</dd></div>
                <div><dt>Paid</dt><dd className="num">{inr(selected.paidAmount)}</dd></div>
                <div><dt>Pending</dt><dd className="num">{inr(selected.pendingAmount)}</dd></div>
              </dl>
              {settings.error && <div className="alert alert-warning">Could not load gym settings (UPI QR may be unavailable).</div>}
              <PayForm key={selected.id} membership={selected} settings={settings.data} onPaid={done} />
            </>
          )}
        </div>
      )}
    </>
  )
}
