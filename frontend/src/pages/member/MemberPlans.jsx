import { useState } from 'react'
import { useNavigate, useOutletContext } from 'react-router-dom'
import toast from 'react-hot-toast'
import Modal from '../../components/common/Modal'
import { AsyncState, PageHead } from '../../components/common/ui'
import useFetch from '../../hooks/useFetch'
import { meApi, publicApi } from '../../services/endpoints'
import { duration, errMsg, fmtDate, inr } from '../../utils/format'

export default function MemberPlans() {
  const dash = useOutletContext()
  const plans = useFetch(() => publicApi.plans())
  const navigate = useNavigate()
  const [pick, setPick] = useState(null)
  const [payOption, setPayOption] = useState('CASH')
  const [busy, setBusy] = useState(false)

  const ms = dash.data?.currentMembership
  const isActive = ms && ms.status === 'ACTIVE' && new Date(ms.endDate + 'T23:59:59') >= new Date()
  const waiting = ms?.status === 'PENDING_PAYMENT'

  const confirm = async () => {
    setBusy(true)
    try {
      if (isActive) await meApi.renew(ms.id, { planId: pick.id })
      else await meApi.choose({ planId: pick.id, payOption })
      toast.success(isActive ? 'Renewal created. Pay to confirm it.' : 'Plan selected. Pay to activate it.')
      setPick(null); dash.reload(); navigate('/member')
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  return (
    <>
      <PageHead title={isActive ? 'Renew your membership' : 'Choose a plan'}
        subtitle={isActive ? `Your current plan ends on ${fmtDate(ms.endDate)}. Renewing early continues from that date.` : 'Pick a plan, then pay in cash or by UPI QR.'} />
      {waiting && <div className="alert alert-warning">You already have a membership waiting for payment. Pay it from the Dashboard first.</div>}
      <AsyncState loading={plans.loading} error={plans.error} onRetry={plans.reload} empty={plans.data?.length === 0}
        emptyTitle="No plans yet" emptyText="The gym has not added plans yet." rows={4}>
        <div className="grid grid-3">
          {plans.data?.map((p) => (
            <article key={p.id} className="card stack">
              <h2>{p.name}</h2>
              <p className="lp-price">{inr(p.finalPrice)}</p>
              <p className="muted">{duration(p)}{p.discount > 0 ? ` · discount ${inr(p.discount)}` : ''}</p>
              {p.benefits && <p>{p.benefits}</p>}
              <button className="btn btn-primary" disabled={waiting} onClick={() => setPick(p)}>{isActive ? 'Renew with this plan' : 'Choose'}</button>
            </article>
          ))}
        </div>
      </AsyncState>
      {pick && (
        <Modal title={`${pick.name} · ${inr(pick.finalPrice)}`} onClose={() => setPick(null)} footer={
          <><button className="btn" onClick={() => setPick(null)} disabled={busy}>Cancel</button>
            <button className="btn btn-primary" onClick={confirm} disabled={busy}>{busy ? 'Please wait...' : 'Confirm'}</button></>}>
          <div className="stack">
            {!isActive && (
              <fieldset className="choice"><legend>How will you pay?</legend>
                <label className="check"><input type="radio" checked={payOption === 'CASH'} onChange={() => setPayOption('CASH')} /><span>Cash at the reception</span></label>
                <label className="check"><input type="radio" checked={payOption === 'QR'} onChange={() => setPayOption('QR')} /><span>Scan the gym QR (UPI)</span></label>
              </fieldset>)}
            <p className="muted">Choosing a plan does not charge you. Your membership activates after the gym confirms your payment.</p>
          </div>
        </Modal>
      )}
    </>
  )
}
