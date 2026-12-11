import { useState } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Modal from '../common/Modal'
import MemberPicker from '../common/MemberPicker'
import { AsyncState, Field } from '../common/ui'
import useFetch from '../../hooks/useFetch'
import { membershipsApi, plansApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors, inr, planLabel } from '../../utils/format'

export default function AssignMembershipModal({ member: initialMember, onClose, onDone }) {
  const [member, setMember] = useState(initialMember || null)
  const [busy, setBusy] = useState(false)
  const plans = useFetch(() => plansApi.list(true))
  const { register, handleSubmit, watch, setError, formState: { errors } } = useForm({ defaultValues: { planId: '', startDate: '', discount: '' } })
  const plan = (plans.data || []).find((p) => String(p.id) === String(watch('planId')))

  const onSubmit = async (v) => {
    if (!member) { toast.error('Select a member first'); return }
    setBusy(true)
    try {
      const body = clean({ memberId: member.id, planId: Number(v.planId), startDate: v.startDate, discount: v.discount === '' ? null : Number(v.discount) })
      const { data } = await membershipsApi.assign(body)
      toast.success('Membership assigned')
      onDone?.(data)
      onClose()
    } catch (e) {
      Object.entries(fieldErrors(e)).forEach(([k, m]) => setError(k, { message: m }))
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }

  return (
    <Modal title="Assign membership" onClose={onClose} footer={
      <>
        <button type="button" className="btn" onClick={onClose} disabled={busy}>Cancel</button>
        <button type="submit" form="assign-form" className="btn btn-primary" disabled={busy}>{busy ? 'Assigning...' : 'Assign'}</button>
      </>}>
      <form id="assign-form" className="stack" onSubmit={handleSubmit(onSubmit)} noValidate>
        {initialMember ? (
          <p>Member: <strong>{initialMember.fullName}</strong> ({initialMember.memberCode})</p>
        ) : <MemberPicker value={member} onChange={setMember} />}
        <AsyncState loading={plans.loading} error={plans.error} onRetry={plans.reload} empty={!plans.data?.length}
          emptyTitle="No active plans" emptyText="Create a membership plan first." rows={2}>
          <Field label="Plan" htmlFor="as-plan" error={errors.planId?.message}>
            <select id="as-plan" className="select" aria-invalid={!!errors.planId} {...register('planId', { required: 'Choose a plan' })}>
              <option value="">Select a plan</option>
              {(plans.data || []).map((p) => <option key={p.id} value={p.id}>{planLabel(p)}</option>)}
            </select>
          </Field>
          {plan && <p className="muted">Plan price {inr(plan.price)}{plan.discount ? `, plan discount ${inr(plan.discount)}` : ''}.</p>}
          <div className="form-grid">
            <Field label="Start date (optional)" htmlFor="as-start" error={errors.startDate?.message}>
              <input id="as-start" type="date" className="input" {...register('startDate')} />
            </Field>
            <Field label="Extra discount (optional)" htmlFor="as-disc" error={errors.discount?.message}>
              <input id="as-disc" type="number" min="0" step="0.01" className="input num" {...register('discount', { min: { value: 0, message: 'Cannot be negative' } })} />
            </Field>
          </div>
        </AsyncState>
      </form>
    </Modal>
  )
}
