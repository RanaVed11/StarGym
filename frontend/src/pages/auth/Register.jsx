import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Icon from '../../components/common/Icon'
import { Field } from '../../components/common/ui'
import { useAuth } from '../../context/AuthContext'
import { publicApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors } from '../../utils/format'
import { homePath } from '../../utils/roles'

/** New candidate: fill the form, verify the email with a code, and the member profile + Member ID are created. */
export default function Register() {
  const { user, startSession } = useAuth()
  const navigate = useNavigate()
  const [step, setStep] = useState('form')
  const [email, setEmail] = useState('')
  const [devOtp, setDevOtp] = useState(null)
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)
  const form = useForm({ defaultValues: { fullName: '', email: '', phone: '', dateOfBirth: '', gender: '', address: '', emergencyContact: '', trainer: '' } })
  const codeForm = useForm({ defaultValues: { code: '' } })
  const { errors } = form.formState

  if (user) return <Navigate to={homePath(user.role)} replace />

  const submit = async (v) => {
    setServerError(''); setBusy(true)
    try {
      const { trainer, ...rest } = v
      const { data } = await publicApi.registerStart({ ...clean(rest), personalTrainerRequired: trainer === 'YES' })
      setEmail(v.email.trim()); setDevOtp(data.devOtp || null); setStep('code')
      toast.success('Check your email for the code')
    } catch (e) {
      Object.entries(fieldErrors(e)).forEach(([k, m]) => form.setError(k === 'personalTrainerRequired' ? 'trainer' : k, { message: m }))
      setServerError(errMsg(e))
    } finally { setBusy(false) }
  }

  const verify = async (v) => {
    setServerError(''); setBusy(true)
    try {
      const { data } = await publicApi.registerVerify({ email, code: v.code.trim() })
      startSession(data)
      toast.success('Registration complete. Welcome!')
      navigate('/member', { replace: true })
    } catch (e) { setServerError(errMsg(e)) } finally { setBusy(false) }
  }

  return (
    <div className="login">
      <section className="login-brand" aria-label="About StarGym">
        <Link className="brand" to="/"><span className="brand-mark brand-mark-light"><Icon name="pulse" color="#0F766E" size={20} /></span><span>StarGym</span></Link>
        <div>
          <h1>Start your fitness journey.</h1>
          <p>Register once, verify your email, and get your own Member ID. No password to remember.</p>
        </div>
        <small className="login-foot">&copy; StarGym</small>
      </section>
      <section className="login-panel">
        {step === 'form' ? (
          <form className="card login-card wide" onSubmit={form.handleSubmit(submit)} noValidate>
            <div><h2>Create your member account</h2><p className="muted">Already registered? <Link to="/login">Sign in</Link></p></div>
            {serverError && <div className="alert alert-error" role="alert">{serverError}</div>}
            <div className="form-grid">
              <Field label="Full name *" htmlFor="r-name" error={errors.fullName?.message}>
                <input id="r-name" className="input" aria-invalid={!!errors.fullName} {...form.register('fullName', { required: 'Enter your name' })} />
              </Field>
              <Field label="Email *" htmlFor="r-email" error={errors.email?.message}>
                <input id="r-email" type="email" className="input" aria-invalid={!!errors.email}
                  {...form.register('email', { required: 'Enter your email', pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a valid email' } })} />
              </Field>
              <Field label="Phone *" htmlFor="r-phone" error={errors.phone?.message} hint="10-digit Indian mobile number">
                <input id="r-phone" type="tel" className="input num" aria-invalid={!!errors.phone}
                  {...form.register('phone', { required: 'Enter your phone', pattern: { value: /^[6-9]\d{9}$/, message: 'Enter a valid 10-digit mobile number' } })} />
              </Field>
              <Field label="Date of birth" htmlFor="r-dob" error={errors.dateOfBirth?.message}>
                <input id="r-dob" type="date" className="input" {...form.register('dateOfBirth')} />
              </Field>
              <Field label="Gender (optional)" htmlFor="r-gender">
                <select id="r-gender" className="select" {...form.register('gender')}>
                  <option value="">Prefer not to say</option><option value="MALE">Male</option><option value="FEMALE">Female</option><option value="OTHER">Other</option>
                </select>
              </Field>
              <Field label="Emergency contact (optional)" htmlFor="r-emg"><input id="r-emg" className="input" {...form.register('emergencyContact')} /></Field>
              <Field label="Address (optional)" htmlFor="r-addr" full><input id="r-addr" className="input" {...form.register('address')} /></Field>
            </div>
            <fieldset className="choice" aria-describedby="r-trainer-err">
              <legend>Do you need a Personal Trainer for your fitness journey? *</legend>
              <label className="check"><input type="radio" value="YES" {...form.register('trainer', { required: 'Please choose Yes or No' })} /><span>Yes</span></label>
              <label className="check"><input type="radio" value="NO" {...form.register('trainer', { required: 'Please choose Yes or No' })} /><span>No</span></label>
              <p className="hint">Optional service. You can still join without one and request a trainer later.</p>
              {errors.trainer && <span id="r-trainer-err" className="error" role="alert">{errors.trainer.message}</span>}
            </fieldset>
            <button className="btn btn-primary" type="submit" disabled={busy}>{busy ? 'Sending code...' : 'Send verification code'}</button>
          </form>
        ) : (
          <form className="card login-card" onSubmit={codeForm.handleSubmit(verify)} noValidate>
            <div><h2>Verify your email</h2><p className="muted">We sent a 6-digit code to <strong>{email}</strong>.</p></div>
            {devOtp && <div className="alert alert-warning" role="status">Demo mode: your code is <strong className="num">{devOtp}</strong></div>}
            {serverError && <div className="alert alert-error" role="alert">{serverError}</div>}
            <Field label="6-digit code" htmlFor="r-code" error={codeForm.formState.errors.code?.message}>
              <input id="r-code" className="input num" inputMode="numeric" autoComplete="one-time-code" maxLength={6} autoFocus
                aria-invalid={!!codeForm.formState.errors.code}
                {...codeForm.register('code', { required: 'Enter the code', pattern: { value: /^\d{6}$/, message: 'The code has 6 digits' } })} />
            </Field>
            <button className="btn btn-primary" type="submit" disabled={busy}>{busy ? 'Verifying...' : 'Verify and finish'}</button>
            <button className="btn btn-ghost" type="button" onClick={() => { setStep('form'); setServerError(''); setDevOtp(null) }}>Back</button>
          </form>
        )}
      </section>
    </div>
  )
}
