import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Icon from '../../components/common/Icon'
import { Field } from '../../components/common/ui'
import { useAuth } from '../../context/AuthContext'
import { errMsg } from '../../utils/format'
import { homePath } from '../../utils/roles'

/** Passwordless sign-in for owner, staff and members: email -> 6-digit code. */
export default function Login() {
  const { user, requestOtp, verifyOtp } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [step, setStep] = useState('email')
  const [email, setEmail] = useState('')
  const [devOtp, setDevOtp] = useState(null)
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)
  const emailForm = useForm({ defaultValues: { email: '' } })
  const codeForm = useForm({ defaultValues: { code: '' } })

  if (user) return <Navigate to={homePath(user.role)} replace />

  const sendCode = async (v) => {
    setServerError(''); setBusy(true)
    try {
      const { data } = await requestOtp(v.email)
      setEmail(v.email.trim()); setDevOtp(data.devOtp || null); setStep('code')
      toast.success('If this email is registered, a code is on its way')
    } catch (e) { setServerError(errMsg(e)) } finally { setBusy(false) }
  }

  const verify = async (v) => {
    setServerError(''); setBusy(true)
    try {
      const u = await verifyOtp(email, v.code)
      toast.success(`Welcome, ${u.fullName || u.username}`)
      const from = location.state?.from?.pathname
      navigate(from && from !== '/login' ? from : homePath(u.role), { replace: true })
    } catch (e) { setServerError(errMsg(e)) } finally { setBusy(false) }
  }

  return (
    <div className="login">
      <section className="login-brand" aria-label="About StarGym">
        <Link className="brand" to="/"><span className="brand-mark brand-mark-light"><Icon name="pulse" color="#0F766E" size={20} /></span><span>StarGym</span></Link>
        <div>
          <h1>Sign in without a password.</h1>
          <p>Enter your email and we send you a one-time code. Owners, staff and members all sign in the same way.</p>
        </div>
        <small className="login-foot">&copy; StarGym</small>
      </section>
      <section className="login-panel">
        {step === 'email' ? (
          <form className="card login-card" onSubmit={emailForm.handleSubmit(sendCode)} noValidate>
            <div><h2>Sign in</h2><p className="muted">We will email you a 6-digit code.</p></div>
            {serverError && <div className="alert alert-error" role="alert">{serverError}</div>}
            <Field label="Email" htmlFor="email" error={emailForm.formState.errors.email?.message}>
              <input id="email" type="email" className="input" autoComplete="email" autoFocus
                aria-invalid={!!emailForm.formState.errors.email}
                {...emailForm.register('email', { required: 'Enter your email', pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a valid email' } })} />
            </Field>
            <button className="btn btn-primary" type="submit" disabled={busy}>{busy ? 'Sending...' : 'Send code'}</button>
            <p className="muted center">New here? <Link to="/register">Register as a member</Link></p>
          </form>
        ) : (
          <form className="card login-card" onSubmit={codeForm.handleSubmit(verify)} noValidate>
            <div><h2>Enter your code</h2><p className="muted">Sent to <strong>{email}</strong>. It is valid for 5 minutes.</p></div>
            {devOtp && <div className="alert alert-warning" role="status">Demo mode: your code is <strong className="num">{devOtp}</strong></div>}
            {serverError && <div className="alert alert-error" role="alert">{serverError}</div>}
            <Field label="6-digit code" htmlFor="code" error={codeForm.formState.errors.code?.message}>
              <input id="code" className="input num" inputMode="numeric" autoComplete="one-time-code" maxLength={6} autoFocus
                aria-invalid={!!codeForm.formState.errors.code}
                {...codeForm.register('code', { required: 'Enter the code', pattern: { value: /^\d{6}$/, message: 'The code has 6 digits' } })} />
            </Field>
            <button className="btn btn-primary" type="submit" disabled={busy}>{busy ? 'Checking...' : 'Sign in'}</button>
            <button className="btn btn-ghost" type="button" onClick={() => { setStep('email'); setServerError(''); setDevOtp(null) }}>Use a different email or resend</button>
          </form>
        )}
      </section>
    </div>
  )
}
