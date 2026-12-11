import { useEffect, useState } from 'react'
import { membersApi } from '../../services/endpoints'
import useFetch, { useDebounced } from '../../hooks/useFetch'
import { StatusBadge, ErrorBox } from './ui'

/** Search members by name/phone/code and pick one. */
export default function MemberPicker({ value, onChange, label = 'Find member', autoFocus }) {
  const [text, setText] = useState('')
  const q = useDebounced(text.trim())
  const { data, loading, error } = useFetch(
    () => (q.length >= 2 ? membersApi.list({ q, size: 8 }) : Promise.resolve({ data: null })),
    [q],
  )
  useEffect(() => { if (!value) setText('') }, [value])

  if (value) {
    return (
      <div className="picked">
        <div>
          <div className="cell-main">{value.fullName}</div>
          <div className="cell-sub">{value.memberCode} · {value.phone}</div>
        </div>
        <StatusBadge value={value.status} />
        <button type="button" className="btn btn-sm" onClick={() => onChange(null)}>Change</button>
      </div>
    )
  }
  const results = data?.content || []
  return (
    <div className="field">
      <label htmlFor="member-picker">{label}</label>
      <input id="member-picker" className="input" type="search" autoComplete="off" autoFocus={autoFocus}
        placeholder="Name, phone or member code (min 2 characters)" value={text} onChange={(e) => setText(e.target.value)} />
      {error && <ErrorBox message={error} />}
      {q.length >= 2 && !error && (
        <ul className="picker-list" aria-label="Matching members" aria-busy={loading}>
          {loading && !results.length && <li className="muted picker-note">Searching...</li>}
          {!loading && !results.length && <li className="muted picker-note">No members found.</li>}
          {results.map((m) => (
            <li key={m.id}>
              <button type="button" onClick={() => onChange(m)}>
                <span className="cell-main">{m.fullName}</span>
                <span className="cell-sub">{m.memberCode} · {m.phone}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
