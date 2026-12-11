import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { homePath } from '../utils/roles'

/**
 * Frontend route guards only decide what to SHOW. They do not secure anything:
 * anyone can call the API directly. The backend enforces every permission.
 */
export default function ProtectedRoute({ roles }) {
  const { user } = useAuth()
  const location = useLocation()
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />
  if (roles && !roles.includes(user.role)) return <Navigate to={homePath(user.role)} replace />
  return <Outlet />
}
