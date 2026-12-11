import { Link } from 'react-router-dom'
import Icon from '../../components/common/Icon'
import { useAuth } from '../../context/AuthContext'
import useFetch from '../../hooks/useFetch'
import { publicApi } from '../../services/endpoints'
import { homePath } from '../../utils/roles'
import { duration, inr } from '../../utils/format'

const FEATURES = [
  ['Register online', 'Create your member profile in a minute and get your own unique Member ID.'],
  ['Passwordless sign-in', 'Sign in with a one-time code sent to your email. Nothing to remember.'],
  ['Flexible plans', 'Monthly, quarterly, half-yearly and yearly plans set by your gym.'],
  ['Cash or UPI QR', 'Pay at the reception or scan the gym QR. Every payment is verified before it counts.'],
  ['PDF receipts', 'A receipt is created for every confirmed payment and emailed to you.'],
  ['Expiry reminders', 'Email reminders 7, 3 and 1 day before expiry, and on the expiry day.'],
]

const WHY = [
  ['Clear pricing', 'Plan prices and durations shown here come straight from the gym.'],
  ['Your data stays yours', 'You only ever see your own profile, payments and attendance.'],
  ['No surprises', 'Reminders arrive before your membership ends, not after.'],
  ['Trainer on request', 'Ask for a personal trainer at sign-up or any time later. It is optional.'],
]

const GALLERY = ['Modern interiors', 'Strength training', 'Free weights', 'Cardio zone', 'Group sessions', 'Personal training']

export default function Landing() {
  const { user } = useAuth()
  const gym = useFetch(() => publicApi.gym())
  const plans = useFetch(() => publicApi.plans())
  const name = gym.data?.gymName || 'StarGym'

  return (
    <div className="lp">
      <header className="lp-nav">
        <Link className="lp-brand" to="/"><span className="brand-mark"><Icon name="pulse" color="#fff" size={20} /></span><span>{name}</span></Link>
        <nav aria-label="Page sections" className="lp-links">
          <a href="#features">Features</a><a href="#plans">Plans</a><a href="#facilities">Facilities</a><a href="#contact">Contact</a>
        </nav>
        <div className="lp-cta">
          {user ? <Link className="btn btn-primary" to={homePath(user.role)}>Open dashboard</Link> : (
            <><Link className="btn" to="/login">Sign in</Link><Link className="btn btn-primary" to="/register">Register</Link></>)}
        </div>
      </header>

      <section className="lp-hero">
        <div className="lp-hero-text">
          <p className="lp-eyebrow">{name}</p>
          <h1>Transform Your Fitness Journey.</h1>
          <p className="lp-lead">Register online, pick a plan, pay at the desk or by UPI QR, and keep track of your membership, receipts and attendance in one place.</p>
          <div className="lp-actions">
            <Link className="btn btn-primary btn-lg" to="/register">Join now</Link>
            <a className="btn btn-lg lp-btn-light" href="#plans">See plans</a>
          </div>
        </div>
        <div className="lp-hero-img" role="img" aria-label="Gym floor with weights and equipment" />
      </section>

      <section className="lp-section" id="about">
        <h2>What is StarGym?</h2>
        <p className="lp-prose">StarGym is the gym-management platform behind {name}. Members get a simple dashboard. Receptionists handle registrations, memberships, payments and check-ins. Owners see the whole business: members, revenue, expenses and reports.</p>
      </section>

      <section className="lp-section" id="features">
        <h2>Features and benefits</h2>
        <div className="lp-grid">
          {FEATURES.map(([t, d]) => (<article className="lp-card" key={t}><h3>{t}</h3><p>{d}</p></article>))}
        </div>
      </section>

      <section className="lp-section" id="plans">
        <h2>Membership plans</h2>
        {plans.loading && <p className="muted">Loading plans...</p>}
        {plans.error && <p className="alert alert-error" role="alert">{plans.error}</p>}
        {plans.data?.length === 0 && <p className="muted">Plans will appear here once the gym adds them.</p>}
        <div className="lp-grid">
          {plans.data?.map((p) => (
            <article className="lp-card lp-plan" key={p.id}>
              <h3>{p.name}</h3>
              <p className="lp-price">{inr(p.finalPrice)}</p>
              <p className="muted">{duration(p)}</p>
              {p.benefits && <p>{p.benefits}</p>}
              <Link className="btn btn-primary" to="/register">Choose after registering</Link>
            </article>
          ))}
        </div>
      </section>

      <section className="lp-section lp-alt" id="why">
        <h2>Why choose this gym</h2>
        <div className="lp-grid">
          {WHY.map(([t, d]) => (<article className="lp-card" key={t}><h3>{t}</h3><p>{d}</p></article>))}
        </div>
      </section>

      <section className="lp-section" id="facilities">
        <h2>Facilities and gallery</h2>
        <div className="lp-gallery">
          {GALLERY.map((g, i) => (
            <figure key={g} className={`lp-tile lp-tile-${i + 1}`}><figcaption>{g}</figcaption></figure>
          ))}
        </div>
        <p className="muted lp-note">Gym photos are added by the gym owner (see frontend/public/images/README.txt).</p>
      </section>

      <section className="lp-section lp-alt" id="contact">
        <h2>Contact and location</h2>
        <address className="lp-contact">
          <p><strong>{name}</strong></p>
          <p>{gym.data?.address || 'Address not added yet.'}</p>
          <p>{gym.data?.contactPhone ? `Phone: ${gym.data.contactPhone}` : 'Phone not added yet.'}</p>
          <p>{gym.data?.contactEmail ? `Email: ${gym.data.contactEmail}` : 'Email not added yet.'}</p>
        </address>
      </section>

      <footer className="lp-footer">
        <div className="lp-brand"><span className="brand-mark"><Icon name="pulse" color="#fff" size={18} /></span><span>{name}</span></div>
        <div className="lp-footer-links"><Link to="/login">Sign in</Link><Link to="/register">Register</Link></div>
        <small>&copy; {new Date().getFullYear()} {name}. Powered by StarGym.</small>
      </footer>
    </div>
  )
}
