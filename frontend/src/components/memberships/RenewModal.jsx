import { useState } from 'react'
import toast from 'react-hot-toast'
import Modal from '../common/Modal'
import { AsyncState } from '../common/ui'
import useFetch from '../../hooks/useFetch'
import { membershipsApi, plansApi } from '../../services/endpoints'
import { errMsg, planLabel } from '../../utils/format'

export default function RenewModal({ membership, onClose, onDone }) {
  const plans = useFetch(() => plansApi.list(true))
  const [planId, setPlanId] = useState(String(membership.planId))
  const [busy, setBusy] = useState(false)

  const submit = async () => {
    setBusy(true)
    try {
      const body = String(membership.planId) === planId ? {} : { planId: Number(planId) }
      const { data } = await membershipsApi.renew(membership.id, body)
      toast.success('Membership renewed')
      onDone?.(data)
      onClose()
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  return (
    <Modal title="Renew membership" onClose={onClose} footer={
      <>
        <button className="btn" onClick={onClose} disabled={busy}>Cancel</button>
        <button className="btn btn-primary" onClick={submit} disabled={busy || plans.loading}>{busy ? 'Renewing...' : 'Renew'}</button>
      </>}>
      <div className="stack">
        <p>Renew <strong>{membership.memberName}</strong> ({membership.planName}). The new membership starts after the current one ends, or today if it has expired.</p>
        <AsyncState loading={plans.loading} error={plans.error} onRetry={plans.reload} rows={2}>
          <div className="field">
            <label htmlFor="rn-plan">Plan</label>
            <select id="rn-plan" className="select" value={planId} onChange={(e) => setPlanId(e.target.value)}>
              {!(plans.data || []).some((p) => String(p.id) === String(membership.planId)) && <option value={membership.planId}>{membership.planName} (current)</option>}
              {(plans.data || []).map((p) => <option key={p.id} value={p.id}>{planLabel(p)}</option>)}
            </select>
          </div>
        </AsyncState>
      </div>
    </Modal>
  )
}
