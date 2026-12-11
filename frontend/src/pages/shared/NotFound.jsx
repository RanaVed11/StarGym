import { Link } from 'react-router-dom'
import { Empty } from '../../components/common/ui'

export default function NotFound() {
  return <div className="card"><Empty title="Page not found" text="This page does not exist or is not available for your role." action={<Link className="btn btn-primary" to="/">Go to dashboard</Link>} /></div>
}
