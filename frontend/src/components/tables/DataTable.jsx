import { AsyncState } from '../common/ui'

/**
 * columns: [{ key, header, render?(row), className?, align? }]
 * The wrapper scrolls horizontally on narrow screens.
 */
export default function DataTable({ columns, rows, rowKey = 'id', loading, error, onRetry, emptyTitle, emptyText, emptyAction, caption }) {
  const items = rows || []
  return (
    <div className="table-wrap">
      <AsyncState loading={loading && !items.length} error={error} onRetry={onRetry}
        empty={!loading && !items.length} emptyTitle={emptyTitle} emptyText={emptyText} emptyAction={emptyAction}>
        <table className="table">
          {caption && <caption className="sr-only">{caption}</caption>}
          <thead>
            <tr>{columns.map((c) => <th key={c.key} scope="col" className={c.align === 'right' ? 'right' : ''}>{c.header}</th>)}</tr>
          </thead>
          <tbody>
            {items.map((r) => (
              <tr key={typeof rowKey === 'function' ? rowKey(r) : r[rowKey]}>
                {columns.map((c) => (
                  <td key={c.key} className={[c.className, c.align === 'right' ? 'right' : ''].filter(Boolean).join(' ')}>
                    {c.render ? c.render(r) : r[c.key] ?? '-'}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </AsyncState>
    </div>
  )
}
