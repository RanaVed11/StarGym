import { useState } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Modal from '../../components/common/Modal'
import { Confirm, Field, PageHead, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import useFetch from '../../hooks/useFetch'
import { plansApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors, inr } from '../../utils/format'

function PlanModal({ plan, onClose, onSaved }) {
  const [busy, setBusy] = useState(false)
  const { register, handleSubmit, setError, formState: { errors } } = useForm({
    defaultValues: plan
      ? { name: plan.name, durationValue: plan.durationValue, durationUnit: plan.durationUnit, price: plan.price, discount: plan.discount ?? '', benefits: plan.benefits ?? '', description: plan.description ?? '' }
      : { name: '', durationValue: 1, durationUnit: 'MONTHS', price: '', discount: '', benefits: '', description: '' },
  })
  const onSubmit = async (v) => {
    setBusy(true)
    try {
      const body = clean({ ...v, durationValue: Number(v.durationValue), price: Number(v.price), discount: v.discount === '' ? null : Number(v.discount) })
      if (plan) await plansApi.update(plan.id, body); else await plansApi.create(body)
      toast.success(plan ? 'Plan updated' : 'Plan created')
      onSaved(); onClose()
    } catch (e) {
      Object.entries(fieldErrors(e)).forEach(([k, m]) => setError(k, { message: m }))
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }
  return (
    <Modal title={plan ? 'Edit plan' : 'New plan'} onClose={onClose} footer={
      <><button className="btn" type="button" onClick={onClose} disabled={busy}>Cancel</button>
        <button className="btn btn-primary" type="submit" form="plan-form" disabled={busy}>{busy ? 'Saving...' : 'Save plan'}</button></>}>
      <form id="plan-form" className="form-grid" onSubmit={handleSubmit(onSubmit)} noValidate>
        <Field label="Name *" htmlFor="pl-name" full error={errors.name?.message}>
          <input id="pl-name" className="input" aria-invalid={!!errors.name} {...register('name', { required: 'Name is required' })} />
        </Field>
        <Field label="Duration *" htmlFor="pl-dur" error={errors.durationValue?.message}>
          <input id="pl-dur" type="number" min="1" className="input num" aria-invalid={!!errors.durationValue}
            {...register('durationValue', { required: 'Required', min: { value: 1, message: 'At least 1' } })} />
        </Field>
        <Field label="Unit" htmlFor="pl-unit">
          <select id="pl-unit" className="select" {...register('durationUnit')}><option value="DAYS">Days</option><option value="MONTHS">Months</option></select>
        </Field>
        <Field label="Price (INR) *" htmlFor="pl-price" error={errors.price?.message}>
          <input id="pl-price" type="number" min="0" step="0.01" className="input num" aria-invalid={!!errors.price}
            {...register('price', { required: 'Price is required', min: { value: 0, message: 'Cannot be negative' } })} />
        </Field>
        <Field label="Discount (INR)" htmlFor="pl-disc" error={errors.discount?.message}>
          <input id="pl-disc" type="number" min="0" step="0.01" className="input num" {...register('discount', { min: { value: 0, message: 'Cannot be negative' } })} />
        </Field>
        <Field label="Benefits" htmlFor="pl-ben" full><input id="pl-ben" className="input" {...register('benefits')} /></Field>
        <Field label="Description" htmlFor="pl-desc" full><textarea id="pl-desc" className="textarea" {...register('description')} /></Field>
      </form>
    </Modal>
  )
}

export default function Plans() {
  const { data, loading, error, reload } = useFetch(() => plansApi.list(false))
  const [editing, setEditing] = useState(null) // null | 'new' | plan
  const [toggle, setToggle] = useState(null)
  const [busy, setBusy] = useState(false)

  const doToggle = async () => {
    setBusy(true)
    try {
      await plansApi.setActive(toggle.id, !toggle.active)
      toast.success(toggle.active ? 'Plan deactivated' : 'Plan activated')
      setToggle(null); reload()
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  const cols = [
    { key: 'name', header: 'Plan', render: (p) => (<><div className="cell-main">{p.name}</div><div className="cell-sub">{p.benefits || ''}</div></>) },
    { key: 'dur', header: 'Duration', render: (p) => `${p.durationValue} ${p.durationUnit.toLowerCase()}` },
    { key: 'price', header: 'Price', align: 'right', className: 'num', render: (p) => inr(p.price) },
    { key: 'discount', header: 'Discount', align: 'right', className: 'num', render: (p) => inr(p.discount) },
    { key: 'active', header: 'Status', render: (p) => <StatusBadge value={p.active ? 'ACTIVE' : 'INACTIVE'} /> },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (p) => (
      <div className="actions"><button className="btn btn-sm" onClick={() => setEditing(p)}>Edit</button>
        <button className="btn btn-sm" onClick={() => setToggle(p)}>{p.active ? 'Deactivate' : 'Activate'}</button></div>) },
  ]

  return (
    <>
      <PageHead title="Membership plans" subtitle="Plans available to assign to members.">
        <button className="btn btn-primary" onClick={() => setEditing('new')}>New plan</button>
      </PageHead>
      <DataTable columns={cols} rows={data} loading={loading} error={error} onRetry={reload} caption="Membership plans"
        emptyTitle="No plans yet" emptyText="Create your first plan." emptyAction={<button className="btn btn-primary" onClick={() => setEditing('new')}>New plan</button>} />
      {editing && <PlanModal plan={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onSaved={reload} />}
      {toggle && <Confirm title={toggle.active ? 'Deactivate plan' : 'Activate plan'} danger={toggle.active} busy={busy}
        text={toggle.active ? `Deactivate "${toggle.name}"? It can no longer be assigned to new members. Existing memberships are not affected.` : `Activate "${toggle.name}"?`}
        confirmLabel={toggle.active ? 'Deactivate' : 'Activate'} onConfirm={doToggle} onClose={() => setToggle(null)} />}
    </>
  )
}
