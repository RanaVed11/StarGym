import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { meApi } from '../../services/endpoints'
import { errMsg, inr } from '../../utils/format'

function loadRazorpay() {
  return new Promise((resolve, reject) => {
    if (window.Razorpay) { resolve(); return }
    const s = document.createElement('script')
    s.src = 'https://checkout.razorpay.com/v1/checkout.js'
    s.onload = resolve
    s.onerror = () => reject(new Error('Could not load the payment window'))
    document.body.appendChild(s)
  })
}

/**
 * The two payment options for a membership that is waiting for payment: CASH at the desk, or the gym's common QR.
 * Nothing here activates a membership: only the gym (after verifying) or the verified gateway webhook can do that.
 */
export default function PayPanel({ membership, dash, onChanged }) {
  const [option, setOption] = useState('CASH')
  const [qr, setQr] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (option !== 'QR' || !dash.hasQr) { setQr(null); return undefined }
    let alive = true
    let url
    meApi.qr().then(({ data }) => { if (alive) { url = URL.createObjectURL(data); setQr(url) } }).catch(() => {})
    return () => { alive = false; if (url) URL.revokeObjectURL(url) }
  }, [option, dash.hasQr])

  const payOnline = async () => {
    setBusy(true)
    try {
      const { data: o } = await meApi.gatewayOrder(membership.id)
      await loadRazorpay()
      const rz = new window.Razorpay({
        key: o.keyId, order_id: o.orderId, amount: o.amountPaise, currency: o.currency, name: dash.gym?.gymName || 'StarGym',
        handler: () => {
          // The browser's success is NOT trusted. The server activates the membership only after the gateway's signed webhook.
          toast('Payment submitted. We are waiting for the bank to confirm it.', { icon: '⏳' })
          setTimeout(onChanged, 5000)
        },
      })
      rz.open()
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  return (
    <section className="card stack" aria-labelledby="pay-h">
      <h2 id="pay-h">Pay for your membership</h2>
      <p>Amount to pay: <strong className="num">{inr(membership.pendingAmount)}</strong> for {membership.planName}. Your membership becomes active only after the gym confirms the payment.</p>
      <fieldset className="choice">
        <legend>How would you like to pay?</legend>
        <label className="check"><input type="radio" name="payopt" checked={option === 'CASH'} onChange={() => setOption('CASH')} /><span>Cash at the reception</span></label>
        <label className="check"><input type="radio" name="payopt" checked={option === 'QR'} onChange={() => setOption('QR')} /><span>Scan the gym QR (UPI)</span></label>
      </fieldset>
      {option === 'CASH' && <p className="alert alert-info">Visit the reception and pay <strong>{inr(membership.pendingAmount)}</strong> in cash. The receptionist confirms it and your receipt is emailed to you.</p>}
      {option === 'QR' && (
        <div className="stack">
          {dash.hasQr ? (qr ? <img className="qr-img" src={qr} alt="Gym UPI QR code" /> : <p className="muted">Loading QR...</p>)
            : <p className="alert alert-warning">The gym has not uploaded a QR yet. Please pay in cash.</p>}
          <p className="muted">Scan with any UPI app and pay exactly {inr(membership.pendingAmount)}. Then tell the receptionist: they check the money in the gym's account and confirm it. A screenshot is not proof of payment. Never share your UPI PIN with anyone.</p>
        </div>
      )}
      {dash.onlinePaymentAvailable && (
        <div className="stack">
          <hr />
          <p>Or pay online and get it verified automatically.</p>
          <button className="btn btn-primary" onClick={payOnline} disabled={busy}>{busy ? 'Opening...' : 'Pay online'}</button>
        </div>
      )}
    </section>
  )
}
