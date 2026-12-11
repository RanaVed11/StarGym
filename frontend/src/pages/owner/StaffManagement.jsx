import { useState } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Modal from '../../components/common/Modal'
import { Confirm, Field, PageHead, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import useFetch from '../../hooks/useFetch'
import { staffApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors, fmtDate, inr } from '../../utils/format'

function StaffModal({ staff, onClose, onSaved }) {
  const [busy, setBusy] = useState(false)
  const { register, handleSubmit, setError, formState: { errors } } = useForm({
    defaultValues: staff
      ? { fullName: staff.fullName, phone: staff.phone ?? '', email: staff.email ?? '', position: staff.position ?? '', joiningDate: staff.joiningDate ?? '', salary: staff.salary ?? '' }
      : { fullName: '', phone: '', email: '', position: '', joiningDate: '', salary: '' },
  })
  const onSubmit = async (v) => {
    setBusy(true)
    try {
      const body = clean({ ...v, salary: v.salary === '' ? null : Number(v.salary) })
      if (staff) await staffApi.update(staff.id, body); else await staffApi.create(body)
      toast.success(staff ? 'Staff updated' : 'Staff member created')
      onSaved(); onClose()
    } catch (e) {
      Object.entries(fieldErrors(e)).forEach(([k, m]) => setError(k, { message: m }))
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }
  return (
    <Modal title={staff ? 'Edit staff' : 'New staff member'} onClose={onClose} footer={
      <><button className="btn" type="button" onClick={onClose} disabled={busy}>Cancel</button>
        <button className="btn btn-primary" type="submit" form="staff-form" disabled={busy}>{busy ? 'Saving...' : 'Save'}</button></>}>
      <form id="staff-form" className="form-grid" onSubmit={handleSubmit(onSubmit)} noValidate>
        <Field label="Full name *" htmlFor="st-name" full error={errors.fullName?.message}>
          <input id="st-name" className="input" aria-invalid={!!errors.fullName} {...register('fullName', { required: 'Full name is required' })} />
        </Field>
        <Field label="Phone" htmlFor="st-phone" error={errors.phone?.message}><input id="st-phone" className="input num" {...register('phone')} /></Field>
        <Field label="Email (used to sign in) *" htmlFor="st-email" error={errors.email?.message} hint="Staff sign in with a code emailed to this address. No password.">
          <input id="st-email" type="email" className="input" aria-invalid={!!errors.email} {...register('email', { required: 'Email is required', pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a valid email' } })} /></Field>
        <Field label="Position" htmlFor="st-pos"><input id="st-pos" className="input" {...register('position')} /></Field>
        <Field label="Joining date" htmlFor="st-join"><input id="st-join" type="date" className="input" {...register('joiningDate')} /></Field>
        <Field label="Salary (INR)" htmlFor="st-sal" error={errors.salary?.message}><input id="st-sal" type="number" min="0" step="0.01" className="input num" {...register('salary')} /></Field>
      </form>
    </Modal>
  )
}

export default function StaffManagement() {
  const { data, loading, error, reload } = useFetch(() => staffApi.list())
  const [editing, setEditing] = useState(null)
  const [toggle, setToggle] = useState(null)
  const [busy, setBusy] = useState(false)

  const doToggle = async () => {
    setBusy(true)
    try {
      await staffApi.setActive(toggle.id, !toggle.active)
      toast.success(toggle.active ? 'Staff deactivated' : 'Staff activated')
      setToggle(null); reload()
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  const cols = [
    { key: 'fullName', header: 'Name', render: (s) => (<><div className="cell-main">{s.fullName}</div><div className="cell-sub">{s.email}</div></>) },
    { key: 'position', header: 'Position' },
    { key: 'phone', header: 'Phone', className: 'num' },
    { key: 'joiningDate', header: 'Joined', render: (s) => fmtDate(s.joiningDate) },
    { key: 'salary', header: 'Salary', align: 'right', className: 'num', render: (s) => (s.salary == null ? '-' : inr(s.salary)) },
    { key: 'active', header: 'Status', render: (s) => <StatusBadge value={s.active ? 'ACTIVE' : 'INACTIVE'} /> },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (s) => (
      <div className="actions"><button className="btn btn-sm" onClick={() => setEditing(s)}>Edit</button>
        <button className="btn btn-sm" onClick={() => setToggle(s)}>{s.active ? 'Deactivate' : 'Activate'}</button></div>) },
  ]

  return (
    <>
      <PageHead title="Staff management" subtitle="Front-desk accounts and their access.">
        <button className="btn btn-primary" onClick={() => setEditing('new')}>New staff</button>
      </PageHead>
      <DataTable columns={cols} rows={data} loading={loading} error={error} onRetry={reload} caption="Staff"
        emptyTitle="No staff yet" emptyText="Add a front-desk account." />
      {editing && <StaffModal staff={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onSaved={reload} />}
      {toggle && <Confirm title={toggle.active ? 'Deactivate staff' : 'Activate staff'} danger={toggle.active} busy={busy}
        text={toggle.active ? `Deactivate ${toggle.fullName}? They will no longer be able to sign in.` : `Activate ${toggle.fullName}?`}
        confirmLabel={toggle.active ? 'Deactivate' : 'Activate'} onConfirm={doToggle} onClose={() => setToggle(null)} />}
    </>
  )
}
