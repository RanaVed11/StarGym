import { useState } from 'react'
import toast from 'react-hot-toast'
import { downloadBlob, errMsg } from '../../utils/format'

/** Fetches the PDF receipt through the API (so the JWT is sent) and opens or downloads it. */
export default function ReceiptPdfButton({ paymentId, fetcher, label = 'PDF', className = 'btn btn-sm' }) {
  const [busy, setBusy] = useState(false)
  const run = async (download) => {
    setBusy(true)
    try {
      const { data } = await fetcher(paymentId)
      if (download) { downloadBlob(data, `StarGym-receipt-${paymentId}.pdf`) } else {
        const url = URL.createObjectURL(data)
        window.open(url, '_blank', 'noopener')
        setTimeout(() => URL.revokeObjectURL(url), 60000)
      }
    } catch (e) {
      let msg = errMsg(e)
      try { if (e?.response?.data instanceof Blob) msg = JSON.parse(await e.response.data.text()).message || msg } catch { /* keep default */ }
      toast.error(msg)
    } finally { setBusy(false) }
  }
  return (
    <span className="actions">
      <button className={className} onClick={() => run(false)} disabled={busy} aria-label={`View PDF receipt ${paymentId}`}>{busy ? '...' : `View ${label}`}</button>
      <button className={className} onClick={() => run(true)} disabled={busy} aria-label={`Download PDF receipt ${paymentId}`}>Download</button>
    </span>
  )
}
