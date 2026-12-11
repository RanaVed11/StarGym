import { fmtDateTime, inr } from '../../utils/format'

export default function Receipt({ payment, gymName }) {
  return (
    <div className="receipt" id="receipt">
      <div className="receipt-head">
        <h2>{gymName || 'StarGym'}</h2>
        <span className="muted">{payment.type === 'REFUND' ? 'Refund receipt' : 'Payment receipt'}</span>
      </div>
      <dl>
        <dt>Receipt no.</dt><dd>{payment.receiptNo}</dd>
        <dt>Date</dt><dd>{fmtDateTime(payment.paidAt)}</dd>
        <dt>Member</dt><dd>{payment.memberName}</dd>
        <dt>Method</dt><dd>{payment.method}</dd>
        {payment.transactionReference && (<><dt>Reference</dt><dd>{payment.transactionReference}</dd></>)}
        <dt>Collected by</dt><dd>{payment.collectedBy || '-'}</dd>
        {payment.notes && (<><dt>Notes</dt><dd>{payment.notes}</dd></>)}
        <dt>Amount</dt><dd className="receipt-amount">{inr(payment.amount)}</dd>
      </dl>
      <p className="muted receipt-foot">Thank you for choosing {gymName || 'StarGym'}.</p>
    </div>
  )
}
