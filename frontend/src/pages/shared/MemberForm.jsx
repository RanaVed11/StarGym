import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import { AsyncState, Field, PageHead } from '../../components/common/ui'
import useFetch from '../../hooks/useFetch'
import { membersApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors } from '../../utils/format'

const EMPTY = { fullName: '', phone: '', email: '', dateOfBirth: '', gender: '', address: '', emergencyContact: '', notes: '', personalTrainerRequired: 'NO' }

function Form({ member }) {
  const navigate = useNavigate()
  const [busy, setBusy] = useState(false)
  const { register, handleSubmit, reset, setError, formState: { errors } } = useForm({ defaultValues: EMPTY })
  useEffect(() => {
    if (member) reset({ ...Object.fromEntries(Object.keys(EMPTY).map((k) => [k, member[k] ?? ''])), personalTrainerRequired: member.personalTrainerRequired ? 'YES' : 'NO' })
  }, [member, reset])

  const onSubmit = async (v) => {
    setBusy(true)
    try {
      const { personalTrainerRequired, ...rest } = v
      const body = { ...clean(rest), personalTrainerRequired: personalTrainerRequired === 'YES' }
      const { data } = member ? await membersApi.update(member.id, body) : await membersApi.create(body)
      toast.success(member ? 'Member updated' : `Member registered (${data.memberCode})`)
      navigate(`/members/${data.id}`)
    } catch (e) {
      const fe = fieldErrors(e)
      Object.entries(fe).forEach(([k, m]) => setError(k, { message: m }))
      if (e?.response?.status === 409) setError('phone', { message: errMsg(e) })
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }

  return (
    <form className="card" onSubmit={handleSubmit(onSubmit)} noValidate>
      <div className="form-grid">
        <Field label="Full name *" htmlFor="fullName" error={errors.fullName?.message}>
          <input id="fullName" className="input" aria-invalid={!!errors.fullName} {...register('fullName', { required: 'Full name is required' })} />
        </Field>
        <Field label="Phone *" htmlFor="phone" error={errors.phone?.message}>
          <input id="phone" type="tel" className="input num" aria-invalid={!!errors.phone}
            {...register('phone', { required: 'Phone is required', pattern: { value: /^[0-9+\-\s]{7,15}$/, message: 'Enter a valid phone number' } })} />
        </Field>
        <Field label="Email (member can sign in with it)" htmlFor="email" error={errors.email?.message}>
          <input id="email" type="email" className="input" aria-invalid={!!errors.email}
            {...register('email', { pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a valid email' } })} />
        </Field>
        <Field label="Date of birth" htmlFor="dob" error={errors.dateOfBirth?.message}>
          <input id="dob" type="date" className="input" {...register('dateOfBirth')} />
        </Field>
        <Field label="Gender" htmlFor="gender" error={errors.gender?.message}>
          <select id="gender" className="select" {...register('gender')}>
            <option value="">Not specified</option>
            <option value="MALE">Male</option>
            <option value="FEMALE">Female</option>
            <option value="OTHER">Other</option>
          </select>
        </Field>
        <Field label="Emergency contact" htmlFor="emergency" error={errors.emergencyContact?.message}>
          <input id="emergency" className="input" {...register('emergencyContact')} />
        </Field>
        <Field label="Address" htmlFor="address" full error={errors.address?.message}>
          <input id="address" className="input" {...register('address')} />
        </Field>
        <fieldset className="choice full">
          <legend>Does the member need a Personal Trainer?</legend>
          <label className="check"><input type="radio" value="YES" {...register('personalTrainerRequired')} /><span>Yes</span></label>
          <label className="check"><input type="radio" value="NO" {...register('personalTrainerRequired')} /><span>No</span></label>
        </fieldset>
        <Field label="Notes" htmlFor="notes" full error={errors.notes?.message}>
          <textarea id="notes" className="textarea" {...register('notes')} />
        </Field>
      </div>
      <div className="form-actions">
        <Link className="btn" to={member ? `/members/${member.id}` : '/members'}>Cancel</Link>
        <button className="btn btn-primary" type="submit" disabled={busy}>{busy ? 'Saving...' : member ? 'Save changes' : 'Register member'}</button>
      </div>
    </form>
  )
}

export default function MemberForm() {
  const { id } = useParams()
  const { data, loading, error, reload } = useFetch(() => (id ? membersApi.get(id) : Promise.resolve({ data: null })), [id])
  return (
    <>
      <PageHead title={id ? 'Edit member' : 'Register member'} subtitle={id ? undefined : 'Add a new member. A member code is generated automatically.'} />
      <AsyncState loading={id && loading} error={error} onRetry={reload} rows={6}>
        <Form member={data} key={data?.id || 'new'} />
      </AsyncState>
    </>
  )
}
