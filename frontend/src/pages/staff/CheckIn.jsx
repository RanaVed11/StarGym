import { useState } from 'react'
import toast from 'react-hot-toast'
import { Link } from 'react-router-dom'
import { Field, PageHead, StatusBadge } from '../../components/common/ui'
import DataTable from '../../components/tables/DataTable'
import useFetch from '../../hooks/useFetch'
import { attendanceApi, membersApi } from '../../services/endpoints'
import { errMsg, fmtDate, fmtTime } from '../../utils/format'

export default function CheckIn() {
  const [code, setCode] = useState('')
  const [member, setMember] = useState(null)
  const [lookupErr, setLookupErr] = useState('')
  const [actionErr, setActionErr] = useState('')
  const [busy, setBusy] = useState(false)
  const inside = useFetch(() => attendanceApi.inside())

  const lookup = async (e) => {
    e.preventDefault()
    const c = code.trim()
    if (!c) return
    setBusy(true); setMember(null); setLookupErr(''); setActionErr('')
    try {
      const { data } = await membersApi.list({ q: c, size: 10 })
      const found = data.content.find((m) => m.memberCode.toLowerCase() === c.toLowerCase())
      if (found) setMember(found)
      else setLookupErr(`No member found with code "${c}".`)
    } catch (err) { setLookupErr(errMsg(err)) } finally { setBusy(false) }
  }

  const act = async (type, memberCode, name) => {
    setBusy(true); setActionErr('')
    try {
      await (type === 'in' ? attendanceApi.checkIn(memberCode) : attendanceApi.checkOut(memberCode))
      toast.success(`${name || memberCode} checked ${type === 'in' ? 'in' : 'out'}`)
      inside.reload()
      if (member?.memberCode === memberCode) { setMember(null); setCode('') }
    } catch (err) {
      const msg = errMsg(err)
      setActionErr(msg)
      toast.error(msg)
    } finally { setBusy(false) }
  }

  const cols = [
    { key: 'memberName', header: 'Member', render: (a) => <Link to={`/members/${a.memberId}`} className="cell-main">{a.memberName}</Link> },
    { key: 'memberCode', header: 'Code', className: 'num' },
    { key: 'checkInAt', header: 'Since', className: 'num', render: (a) => fmtTime(a.checkInAt) },
    { key: 'a', header: <span className="sr-only">Actions</span>, render: (a) => (
      <div className="actions"><button className="btn btn-sm" disabled={busy} onClick={() => act('out', a.memberCode, a.memberName)}>Check out</button></div>) },
  ]

  return (
    <>
      <PageHead title="Check-in" subtitle="Look up a member by code, then check them in or out." />
      <div className="grid grid-2">
        <section className="card" aria-labelledby="ci-h">
          <h2 id="ci-h" className="section-title">Member lookup</h2>
          <form className="row nowrap" onSubmit={lookup}>
            <div className="grow"><Field label="Member code" htmlFor="ci-code" hint="For example GYM-10001">
              <input id="ci-code" className="input" autoFocus autoComplete="off" value={code} onChange={(e) => setCode(e.target.value)} placeholder="GYM-10001" />
            </Field></div>
            <button className="btn btn-primary align-end" type="submit" disabled={busy || !code.trim()}>Find</button>
          </form>
          {lookupErr && <div className="alert alert-error mt" role="alert">{lookupErr}</div>}
          {member && (
            <div className="member-card mt">
              <div className="row"><div><div className="cell-main">{member.fullName}</div><div className="cell-sub">{member.memberCode} · {member.phone}</div></div><span className="spacer" /><StatusBadge value={member.status} /></div>
              <p className="muted">Membership: {member.currentMembershipStatus ? <><StatusBadge value={member.currentMembershipStatus} /> ends {fmtDate(member.currentMembershipEnd)}</> : 'none'}</p>
              <div className="row">
                <button className="btn btn-primary" disabled={busy} onClick={() => act('in', member.memberCode, member.fullName)}>Check in</button>
                <button className="btn" disabled={busy} onClick={() => act('out', member.memberCode, member.fullName)}>Check out</button>
                <Link className="btn btn-ghost" to={`/renewals?memberId=${member.id}`}>Renew</Link>
              </div>
            </div>
          )}
          {actionErr && <div className="alert alert-error mt" role="alert">{actionErr}</div>}
        </section>
        <section aria-labelledby="in-h">
          <h2 id="in-h" className="section-title">Currently inside {inside.data ? `(${inside.data.length})` : ''}</h2>
          <DataTable columns={cols} rows={inside.data} loading={inside.loading} error={inside.error} onRetry={inside.reload}
            emptyTitle="Nobody inside" emptyText="Members who check in will appear here." caption="Members currently inside" />
        </section>
      </div>
    </>
  )
}
