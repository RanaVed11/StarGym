import { useEffect, useRef, useState } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import { AsyncState, Field, PageHead } from '../../components/common/ui'
import useFetch from '../../hooks/useFetch'
import { settingsApi } from '../../services/endpoints'
import { clean, errMsg, fieldErrors } from '../../utils/format'

function DetailsForm({ settings, onSaved }) {
  const [busy, setBusy] = useState(false)
  const { register, handleSubmit, setError, formState: { errors } } = useForm({ defaultValues: { gymName: settings.gymName || '', upiId: settings.upiId || '', contactPhone: settings.contactPhone || '', contactEmail: settings.contactEmail || '', address: settings.address || '', staffCanAssignTrainer: !!settings.staffCanAssignTrainer } })
  const onSubmit = async (v) => {
    setBusy(true)
    try { await settingsApi.update({ ...clean(v), staffCanAssignTrainer: !!v.staffCanAssignTrainer }); toast.success('Settings saved'); onSaved() } catch (e) {
      Object.entries(fieldErrors(e)).forEach(([k, m]) => setError(k, { message: m }))
      toast.error(errMsg(e))
    } finally { setBusy(false) }
  }
  return (
    <form className="card stack" onSubmit={handleSubmit(onSubmit)} noValidate aria-labelledby="gd-h">
      <h2 id="gd-h">Gym details</h2>
      <Field label="Gym name *" htmlFor="gymName" error={errors.gymName?.message}>
        <input id="gymName" className="input" aria-invalid={!!errors.gymName} {...register('gymName', { required: 'Gym name is required' })} />
      </Field>
      <Field label="UPI ID" htmlFor="upiId" hint="Shown to staff when collecting UPI payments." error={errors.upiId?.message}>
        <input id="upiId" className="input" placeholder="gym@bank" {...register('upiId')} />
      </Field>
      <Field label="Contact phone (shown on website and receipts)" htmlFor="contactPhone" error={errors.contactPhone?.message}><input id="contactPhone" className="input num" {...register('contactPhone')} /></Field>
      <Field label="Contact email" htmlFor="contactEmail" error={errors.contactEmail?.message}><input id="contactEmail" type="email" className="input" {...register('contactEmail')} /></Field>
      <Field label="Address" htmlFor="address" error={errors.address?.message}><input id="address" className="input" {...register('address')} /></Field>
      <label className="check"><input type="checkbox" {...register('staffCanAssignTrainer')} /><span>Allow receptionists to assign personal trainers</span></label>
      <div className="form-actions"><button className="btn btn-primary" type="submit" disabled={busy}>{busy ? 'Saving...' : 'Save settings'}</button></div>
    </form>
  )
}

function QrCard({ settings, onSaved }) {
  const [current, setCurrent] = useState(null)
  const [state, setState] = useState(settings.hasUpiQr ? 'loading' : 'none')
  const [file, setFile] = useState(null)
  const [preview, setPreview] = useState(null)
  const [fileErr, setFileErr] = useState('')
  const [busy, setBusy] = useState(false)
  const input = useRef(null)

  useEffect(() => {
    if (!settings.hasUpiQr) { setState('none'); return undefined }
    let alive = true
    let url
    settingsApi.qr().then(({ data }) => { if (alive) { url = URL.createObjectURL(data); setCurrent(url); setState('ok') } })
      .catch(() => alive && setState('error'))
    return () => { alive = false; if (url) URL.revokeObjectURL(url) }
  }, [settings.hasUpiQr, settings])

  useEffect(() => {
    if (!file) { setPreview(null); return undefined }
    const u = URL.createObjectURL(file)
    setPreview(u)
    return () => URL.revokeObjectURL(u)
  }, [file])

  const pick = (e) => {
    const f = e.target.files?.[0]
    setFileErr('')
    if (!f) { setFile(null); return }
    if (!['image/png', 'image/jpeg'].includes(f.type)) { setFileErr('Choose a PNG or JPG image.'); setFile(null); return }
    if (f.size > 2 * 1024 * 1024) { setFileErr('The image must be 2 MB or smaller.'); setFile(null); return }
    setFile(f)
  }

  const upload = async () => {
    setBusy(true)
    try {
      await settingsApi.uploadQr(file)
      toast.success('UPI QR uploaded')
      setFile(null); if (input.current) input.current.value = ''
      onSaved()
    } catch (e) { toast.error(errMsg(e)) } finally { setBusy(false) }
  }

  return (
    <section className="card stack" aria-labelledby="qr-h">
      <h2 id="qr-h">Gym payment QR</h2>
      <p className="muted">One common QR for all members. Only the owner can upload or replace it; receptionists can only display it.</p>
      <div className="qr-row">
        <div>
          <p className="field-label">Current QR</p>
          <div className="qr-box">
            {state === 'loading' && <div className="skeleton qr-skeleton" />}
            {state === 'ok' && <img className="qr-img" src={current} alt="Current UPI QR code" />}
            {state === 'none' && <p className="muted">No QR uploaded yet.</p>}
            {state === 'error' && <p className="alert alert-error" role="alert">Could not load the QR.</p>}
          </div>
        </div>
        {preview && (
          <div>
            <p className="field-label">New QR (preview)</p>
            <div className="qr-box"><img className="qr-img" src={preview} alt="Preview of the new UPI QR code" /></div>
          </div>
        )}
      </div>
      <Field label="Upload a new QR (PNG or JPG, max 2 MB)" htmlFor="qr-file" error={fileErr}>
        <input id="qr-file" ref={input} type="file" accept="image/png,image/jpeg" className="input file-input" onChange={pick} />
      </Field>
      <div className="form-actions"><button className="btn btn-primary" onClick={upload} disabled={!file || busy}>{busy ? 'Uploading...' : 'Upload QR'}</button></div>
    </section>
  )
}

export default function Settings() {
  const { data, loading, error, reload } = useFetch(() => settingsApi.get())
  return (
    <>
      <PageHead title="Settings" subtitle="Gym name and UPI payment details." />
      <AsyncState loading={loading && !data} error={error} onRetry={reload} rows={6}>
        {data && <div className="grid grid-2"><DetailsForm settings={data} onSaved={reload} key={`d-${data.gymName}-${data.upiId}-${data.contactPhone}-${data.address}`} /><QrCard settings={data} onSaved={reload} /></div>}
      </AsyncState>
    </>
  )
}
