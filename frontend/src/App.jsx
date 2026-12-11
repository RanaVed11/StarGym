import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './routes/ProtectedRoute'
import AppLayout from './layouts/AppLayout'
import Login from './pages/auth/Login'
import Register from './pages/auth/Register'
import Landing from './pages/public/Landing'
import MemberLayout from './pages/member/MemberLayout'
import MemberHome from './pages/member/MemberHome'
import MemberPlans from './pages/member/MemberPlans'
import MemberPayments from './pages/member/MemberPayments'
import MemberAttendance from './pages/member/MemberAttendance'
import MemberNotifications from './pages/member/MemberNotifications'
import Trainers from './pages/shared/Trainers'
import OwnerDashboard from './pages/owner/OwnerDashboard'
import Plans from './pages/owner/Plans'
import Memberships from './pages/owner/Memberships'
import Payments from './pages/owner/Payments'
import StaffManagement from './pages/owner/StaffManagement'
import Reports from './pages/owner/Reports'
import Expenses from './pages/owner/Expenses'
import Settings from './pages/owner/Settings'
import AuditLogs from './pages/owner/AuditLogs'
import StaffDashboard from './pages/staff/StaffDashboard'
import CheckIn from './pages/staff/CheckIn'
import Renewals from './pages/staff/Renewals'
import PaymentCollection from './pages/staff/PaymentCollection'
import Members from './pages/shared/Members'
import MemberProfile from './pages/shared/MemberProfile'
import MemberForm from './pages/shared/MemberForm'
import Attendance from './pages/shared/Attendance'
import Notifications from './pages/shared/Notifications'
import NotFound from './pages/shared/NotFound'

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      {/* Members: their own area only (the backend enforces this too) */}
      <Route element={<ProtectedRoute roles={['MEMBER']} />}>
        <Route path="member" element={<MemberLayout />}>
          <Route index element={<MemberHome />} />
          <Route path="plans" element={<MemberPlans />} />
          <Route path="payments" element={<MemberPayments />} />
          <Route path="attendance" element={<MemberAttendance />} />
          <Route path="notifications" element={<MemberNotifications />} />
        </Route>
      </Route>
      <Route element={<ProtectedRoute roles={['OWNER', 'STAFF']} />}>
        <Route element={<AppLayout />}>
          {/* Both roles */}
          <Route path="members" element={<Members />} />
          <Route path="members/new" element={<MemberForm />} />
          <Route path="members/:id" element={<MemberProfile />} />
          <Route path="members/:id/edit" element={<MemberForm />} />
          <Route path="attendance" element={<Attendance />} />
          <Route path="check-in" element={<CheckIn />} />
          <Route path="renewals" element={<Renewals />} />
          <Route path="collect-payment" element={<PaymentCollection />} />
          <Route path="notifications" element={<Notifications />} />
          <Route path="trainers" element={<Trainers />} />
          {/* Owner only (UX guard; backend enforces) */}
          <Route element={<ProtectedRoute roles={['OWNER']} />}>
            <Route path="dashboard/owner" element={<OwnerDashboard />} />
            <Route path="plans" element={<Plans />} />
            <Route path="memberships" element={<Memberships />} />
            <Route path="payments" element={<Payments />} />
            <Route path="staff" element={<StaffManagement />} />
            <Route path="reports" element={<Reports />} />
            <Route path="expenses" element={<Expenses />} />
            <Route path="settings" element={<Settings />} />
            <Route path="audit-logs" element={<AuditLogs />} />
          </Route>
          <Route element={<ProtectedRoute roles={['STAFF']} />}>
            <Route path="dashboard/staff" element={<StaffDashboard />} />
          </Route>
          <Route path="*" element={<NotFound />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
