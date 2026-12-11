// Which links each role sees. UX only: the backend enforces permissions.
export const OWNER_NAV = [
  { to: '/dashboard/owner', label: 'Dashboard', icon: 'dashboard' },
  { to: '/members', label: 'Members', icon: 'users' },
  { to: '/plans', label: 'Membership Plans', icon: 'tag' },
  { to: '/memberships', label: 'Memberships', icon: 'card' },
  { to: '/payments', label: 'Payments', icon: 'wallet' },
  { to: '/attendance', label: 'Attendance', icon: 'check' },
  { to: '/staff', label: 'Staff Management', icon: 'briefcase' },
  { to: '/trainers', label: 'Trainers', icon: 'users' },
  { to: '/notifications', label: 'Notifications', icon: 'bell' },
  { to: '/reports', label: 'Reports & Analytics', icon: 'chart' },
  { to: '/expenses', label: 'Expenses', icon: 'receipt' },
  { to: '/settings', label: 'Settings', icon: 'settings' },
  { to: '/audit-logs', label: 'Audit Logs', icon: 'shield' },
]

export const STAFF_NAV = [
  { to: '/dashboard/staff', label: 'Dashboard', icon: 'dashboard' },
  { to: '/members/new', label: 'Register Member', icon: 'userplus', exact: true },
  { to: '/members', label: 'Members', icon: 'users', excludes: ['/members/new'] },
  { to: '/check-in', label: 'Check-in', icon: 'check' },
  { to: '/attendance', label: "Today's Attendance", icon: 'clock' },
  { to: '/renewals', label: 'Membership Renewal', icon: 'refresh' },
  { to: '/trainers', label: 'Trainer Requests', icon: 'users' },
  { to: '/collect-payment', label: 'Payment Collection', icon: 'wallet' },
  { to: '/notifications', label: 'Notifications', icon: 'bell' },
]

export const isActive = (item, pathname) => {
  if (item.excludes?.some((x) => pathname === x || pathname.startsWith(x + '/'))) return false
  return pathname === item.to || (!item.exact && pathname.startsWith(item.to + '/'))
}
