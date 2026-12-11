import { useState } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Modal from '../../components/common/Modal'
import { Confirm, Field, PageHead, Pager } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import useFetch from '../../hooks/useFetch'
import { expensesApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors, fmtDate, inr, todayISO } from '../../utils/format'

const CATEGORIES = ['RENT', 'ELECTRICITY', 'SALARY', 'EQUIPMENT', 'MAINTENANCE', 'MARKETING', 'OTHER']
const label = (c) => c.charAt(0) + c.slice(1).toLowerCase()

function ExpenseModal({ onClose, onSaved }) {
  const [busy, setBusy] = useState(false)
  const { register, handleSubmit, setError, formState: { errors } } = useForm({ defaultValues: { category: 'RENT', amount: '', expenseDate: todayISO(), description: '' } })
  const onSubmit = async (v) => {
    setBusy(true)
    try {
      await expensesApi.create(clean({ ...v, amount: Number(v.amount) }))
      toast.success('Expense added'); onSaved(); onClose()
    } catch (e) {
      Object.entries(fieldErrors(e)).forEach(([k, m]) => setError(k, { message: m }))
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }
  return (
    <Modal title="Add expense" onClose={onClose} footer={
      <><button className="btn" type="button" onClick={onClose} disabled={busy}>Cancel</button>
        <button className="btn btn-primary" type="submit" form="exp-form" disabled={busy}>{busy ? 'Saving...' : 'Add expense'}</button></>}>
      <form id="exp-form" className="form-grid" onSubmit={handleSubmit(onSubmit)} noValidate>
        <Field label="Category" htmlFor="ex-cat"><select id="ex-cat" className="select" {...register('category')}>{CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</select></Field>
        <Field label="Amount (INR) *" htmlFor="ex-amt" error={errors.amount?.message}>
          <input id="ex-amt" type="number" step="0.01" className="input num" aria-invalid={!!errors.amount}
            {...register('amount', { required: 'Amount is required', min: { value: 0.01, message: 'Must be greater than 0' } })} />
        </Field>
        <Field label="Date *" htmlFor="ex-date" error={errors.expenseDate?.message}>
          <input id="ex-date" type="date" className="input" aria-invalid={!!errors.expenseDate} {...register('expenseDate', { required: 'Date is required' })} />
        </Field>
        <Field label="Description" htmlFor="ex-desc" full><input id="ex-desc" className="input" {...register('description')} /></Field>
      </form>
    </Modal>
  )
}

export default function Expenses() {
  const [page, setPage] = useState(0)
  const { data, loading, error, reload } = useFetch(() => expensesApi.list({ page, size: 10 }), [page])
  const [adding, setAdding] = useState(false)
  const [del, setDel] = useState(null)
  const [busy, setBusy] = useState(false)

  const doDelete = async () => {
    setBusy(true)
    try {
      await expensesApi.remove(del.id)
      toast.success('Expense deleted'); setDel(null)
      if (page > 0 && data.content.length === 1) setPage(page - 1); else reload()
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  const cols = [
    { key: 'expenseDate', header: 'Date', render: (x) => fmtDate(x.expenseDate) },
    { key: 'category', header: 'Category', render: (x) => <span className="badge">{label(x.category)}</span> },
    { key: 'description', header: 'Description' },
    { key: 'amount', header: 'Amount', align: 'right', className: 'num', render: (x) => inr(x.amount) },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (x) => (
      <div className="actions"><button className="btn btn-sm btn-danger-outline" onClick={() => setDel(x)}>Delete</button></div>) },
  ]

  return (
    <>
      <PageHead title="Expenses" subtitle="Track gym running costs.">
        <button className="btn btn-primary" onClick={() => setAdding(true)}>Add expense</button>
      </PageHead>
      <DataTable columns={cols} rows={data?.content} loading={loading} error={error} onRetry={reload} caption="Expenses"
        emptyTitle="No expenses recorded" emptyText="Add rent, salaries and other costs to see net profit in Reports." />
      <Pager data={data} onPage={setPage} />
      {adding && <ExpenseModal onClose={() => setAdding(false)} onSaved={reload} />}
      {del && <Confirm title="Delete expense" danger busy={busy} confirmLabel="Delete"
        text={`Delete the ${label(del.category)} expense of ${inr(del.amount)} on ${fmtDate(del.expenseDate)}? This cannot be undone.`}
        onConfirm={doDelete} onClose={() => setDel(null)} />}
    </>
  )
}
