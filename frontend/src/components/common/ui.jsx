import Modal from './Modal'

const BADGE = {
  ACTIVE: 'success', PAID: 'success', PAYMENT: 'success', DELIVERED: 'success',
  PENDING_PAYMENT: 'warning', PARTIALLY_PAID: 'warning', SUSPENDED: 'warning',
  EXPIRED: 'error', CANCELLED: 'error', INACTIVE: 'error', UNPAID: 'error', REFUND: 'info', NONE: '',
}

export function StatusBadge({ value }) {
  if (!value) return null
  return <span className={`badge ${BADGE[value] ? 'badge-' + BADGE[value] : ''}`}>{String(value).replaceAll('_', ' ')}</span>
}

export function Field({ label, error, hint, children, full, htmlFor }) {
  return (
    <div className={`field ${full ? 'full' : ''}`}>
      <label htmlFor={htmlFor}>{label}</label>
      {children}
      {hint && !error && <span className="hint">{hint}</span>}
      {error && <span className="error" role="alert">{error}</span>}
    </div>
  )
}

export function PageHead({ title, subtitle, children }) {
  return (
    <div className="page-head">
      <div><h1>{title}</h1>{subtitle && <p>{subtitle}</p>}</div>
      <div className="row">{children}</div>
    </div>
  )
}

export function Empty({ title = 'Nothing here yet', text, action }) {
  return <div className="empty"><h3>{title}</h3>{text && <p>{text}</p>}{action && <div style={{ marginTop: 16 }}>{action}</div>}</div>
}

export function ErrorBox({ message, onRetry }) {
  return (
    <div className="alert alert-error row" role="alert">
      <span>{message}</span>
      {onRetry && <button className="btn btn-sm" onClick={onRetry}>Retry</button>}
    </div>
  )
}

export function SkeletonRows({ rows = 5 }) {
  return (
    <div className="stack" aria-busy="true" aria-label="Loading" style={{ padding: 16 }}>
      {Array.from({ length: rows }).map((_, i) => <div key={i} className="skeleton" style={{ height: 20 }} />)}
    </div>
  )
}

export function Pager({ data, onPage }) {
  if (!data || data.totalPages <= 1) {
    return data ? <div className="pager"><span>{data.totalElements} total</span></div> : null
  }
  return (
    <div className="pager">
      <span>Page {data.page + 1} of {data.totalPages} · {data.totalElements} total</span>
      <div className="row">
        <button className="btn btn-sm" disabled={data.page === 0} onClick={() => onPage(data.page - 1)}>Previous</button>
        <button className="btn btn-sm" disabled={data.page + 1 >= data.totalPages} onClick={() => onPage(data.page + 1)}>Next</button>
      </div>
    </div>
  )
}

export function Confirm({ title, text, confirmLabel = 'Confirm', danger, busy, onConfirm, onClose }) {
  return (
    <Modal title={title} onClose={onClose} footer={
      <>
        <button className="btn" onClick={onClose} disabled={busy}>Cancel</button>
        <button className={`btn ${danger ? 'btn-danger' : 'btn-primary'}`} onClick={onConfirm} disabled={busy}>
          {busy ? 'Please wait...' : confirmLabel}
        </button>
      </>
    }>
      <p>{text}</p>
    </Modal>
  )
}

export function StatCard({ label, value, note }) {
  return (
    <div className="card stat">
      <span className="stat-label">{label}</span>
      <span className="stat-value">{value}</span>
      {note && <span className="stat-note">{note}</span>}
    </div>
  )
}

export function Spinner({ label = 'Loading' }) {
  return <div className="spinner-wrap" role="status"><span className="spinner" /><span className="sr-only">{label}</span></div>
}

/** Shows skeleton / error / empty / content depending on a useFetch result. */
export function AsyncState({ loading, error, onRetry, empty, emptyTitle, emptyText, emptyAction, children, rows }) {
  if (loading) return <SkeletonRows rows={rows} />
  if (error) return <div style={{ padding: 16 }}><ErrorBox message={error} onRetry={onRetry} /></div>
  if (empty) return <Empty title={emptyTitle} text={emptyText} action={emptyAction} />
  return children
}
