import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Modal from '../../components/common/Modal'
import { Field, PageHead, Pager, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import { useAuth } from '../../context/AuthContext'
import useFetch from '../../hooks/useFetch'
import { trainersApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors } from '../../utils/format'

function TrainerModal({ trainer, onClose, onSaved }) {
  const [busy, setBusy] = useState(false)
  const { register, handleSubmit, setError, formState: { errors } } = useForm({
    defaultValues: { fullName: trainer?.fullName ?? '', phone: trainer?.phone ?? '', email: trainer?.email ?? '', specialization: trainer?.specialization ?? '', available: trainer?.available ?? true },
  })
  const onSubmit = async (v) => {
    setBusy(true)
    try {
      const body = clean(v)
      if (trainer) await trainersApi.update(trainer.id, body); else await trainersApi.create(body)
      toast.success('Trainer saved'); onSaved(); onClose()
    } catch (e) {
      Object.entries(fieldErrors(e)).forEach(([k, m]) => setError(k, { message: m }))
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }
  return (
    <Modal title={trainer ? 'Edit trainer' : 'New trainer'} onClose={onClose} footer={
      <><button className="btn" type="button" onClick={onClose} disabled={busy}>Cancel</button>
        <button className="btn btn-primary" type="submit" form="trainer-form" disabled={busy}>{busy ? 'Saving...' : 'Save'}</button></>}>
      <form id="trainer-form" className="form-grid" onSubmit={handleSubmit(onSubmit)} noValidate>
        <Field label="Full name *" htmlFor="tr-name" full error={errors.fullName?.message}><input id="tr-name" className="input" {...register('fullName', { required: 'Name is required' })} /></Field>
        <Field label="Phone" htmlFor="tr-phone" error={errors.phone?.message}><input id="tr-phone" className="input num" {...register('phone')} /></Field>
        <Field label="Email" htmlFor="tr-email" error={errors.email?.message}><input id="tr-email" type="email" className="input" {...register('email')} /></Field>
        <Field label="Specialization" htmlFor="tr-spec" full><input id="tr-spec" className="input" {...register('specialization')} /></Field>
        <label className="check full"><input type="checkbox" {...register('available')} /><span>Available for new members</span></label>
      </form>
    </Modal>
  )
}

function AssignModal({ request, trainers, onClose, onDone }) {
  const [id, setId] = useState('')
  const [busy, setBusy] = useState(false)
  const go = async () => {
    setBusy(true)
    try { await trainersApi.assign(request.memberId, Number(id)); toast.success('Trainer assigned'); onDone(); onClose() }
    catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }
  return (
    <Modal title={`Assign trainer to ${request.fullName}`} onClose={onClose} footer={
      <><button className="btn" onClick={onClose} disabled={busy}>Cancel</button>
        <button className="btn btn-primary" onClick={go} disabled={!id || busy}>{busy ? 'Assigning...' : 'Assign'}</button></>}>
      <Field label="Trainer" htmlFor="as-tr">
        <select id="as-tr" className="select" value={id} onChange={(e) => setId(e.target.value)}>
          <option value="">Select a trainer</option>
          {trainers.filter((t) => t.active && t.available).map((t) => <option key={t.id} value={t.id}>{t.fullName}{t.specialization ? ` (${t.specialization})` : ''}</option>)}
        </select>
      </Field>
    </Modal>
  )
}

export default function Trainers() {
  const { isOwner } = useAuth()
  const trainers = useFetch(() => trainersApi.list())
  const [page, setPage] = useState(0)
  const requests = useFetch(() => trainersApi.requests({ page, size: 10 }), [page])
  const [editing, setEditing] = useState(null)
  const [assign, setAssign] = useState(null)

  const toggle = async (t) => {
    try { await trainersApi.setActive(t.id, !t.active); trainers.reload() } catch (e) { toast.error(errMsg(e)) }
  }

  const reqCols = [
    { key: 'fullName', header: 'Member', render: (r) => <Link className="cell-main" to={`/members/${r.memberId}`}>{r.fullName}</Link> },
    { key: 'memberCode', header: 'Member ID', className: 'num' },
    { key: 'phone', header: 'Phone', className: 'num' },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (r) => <button className="btn btn-sm btn-primary" onClick={() => setAssign(r)}>Assign trainer</button> },
  ]
  const cols = [
    { key: 'fullName', header: 'Trainer', className: 'cell-main' },
    { key: 'specialization', header: 'Specialization' },
    { key: 'phone', header: 'Phone', className: 'num' },
    { key: 'available', header: 'Availability', render: (t) => <StatusBadge value={t.available ? 'ACTIVE' : 'INACTIVE'} /> },
    { key: 'active', header: 'Status', render: (t) => <StatusBadge value={t.active ? 'ACTIVE' : 'INACTIVE'} /> },
    ...(isOwner ? [{ key: 'a', header: <span className="sr-only">Actions</span>, render: (t) => (
      <div className="actions"><button className="btn btn-sm" onClick={() => setEditing(t)}>Edit</button>
        <button className="btn btn-sm" onClick={() => toggle(t)}>{t.active ? 'Deactivate' : 'Activate'}</button></div>) }] : []),
  ]

  return (
    <>
      <PageHead title="Trainers" subtitle="Members who asked for a personal trainer, and your trainer team.">
        {isOwner && <button className="btn btn-primary" onClick={() => setEditing('new')}>New trainer</button>}
      </PageHead>
      <section className="section"><h2 className="section-title">Trainer requests</h2>
        <DataTable columns={reqCols} rows={requests.data?.content} loading={requests.loading} error={requests.error} onRetry={requests.reload}
          caption="Trainer requests" emptyTitle="No pending requests" emptyText="Members who answer Yes to the personal trainer question appear here." />
        <Pager data={requests.data} onPage={setPage} /></section>
      <section className="section"><h2 className="section-title">Trainers</h2>
        <DataTable columns={cols} rows={trainers.data} loading={trainers.loading} error={trainers.error} onRetry={trainers.reload}
          caption="Trainers" emptyTitle="No trainers yet" emptyText={isOwner ? 'Add your first trainer.' : 'The owner has not added trainers yet.'} /></section>
      {editing && <TrainerModal trainer={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onSaved={trainers.reload} />}
      {assign && <AssignModal request={assign} trainers={trainers.data || []} onClose={() => setAssign(null)} onDone={requests.reload} />}
    </>
  )
}
