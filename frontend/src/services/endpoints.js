import api from './api'

export const authApi = {
  requestOtp: (b) => api.post('/auth/otp/request', b),
  verifyOtp: (b) => api.post('/auth/otp/verify', b),
  me: () => api.get('/auth/me'),
}

// No login needed.
export const publicApi = {
  gym: () => api.get('/public/gym'),
  plans: () => api.get('/public/plans'),
  registerStart: (b) => api.post('/public/register/start', b),
  registerVerify: (b) => api.post('/public/register/verify', b),
}

// Member self-service (ROLE_MEMBER only).
export const meApi = {
  dashboard: () => api.get('/me/dashboard'),
  updateProfile: (b) => api.put('/me/profile', b),
  choose: (b) => api.post('/me/memberships', b),
  renew: (id, b) => api.post(`/me/memberships/${id}/renew`, b || {}),
  gatewayOrder: (id) => api.post(`/me/memberships/${id}/gateway-order`),
  requestTrainer: () => api.post('/me/trainer-request'),
  qr: () => api.get('/me/qr', { responseType: 'blob' }),
  receiptPdf: (id) => api.get(`/me/payments/${id}/receipt.pdf`, { responseType: 'blob' }),
  notifications: (params) => api.get('/me/notifications', { params }),
  readNotification: (id) => api.patch(`/me/notifications/${id}/read`),
}

export const trainersApi = {
  list: () => api.get('/trainers'),
  create: (b) => api.post('/trainers', b),
  update: (id, b) => api.put(`/trainers/${id}`, b),
  setActive: (id, active) => api.patch(`/trainers/${id}/status`, { active }),
  requests: (params) => api.get('/trainers/requests', { params }),
  assign: (memberId, trainerId) => api.post(`/members/${memberId}/trainer`, { trainerId }),
}

export const dashboardApi = {
  owner: () => api.get('/dashboard/owner'),
  staff: () => api.get('/dashboard/staff'),
}

export const membersApi = {
  list: (params) => api.get('/members', { params }),
  get: (id) => api.get(`/members/${id}`),
  create: (b) => api.post('/members', b),
  update: (id, b) => api.put(`/members/${id}`, b),
  setStatus: (id, status) => api.patch(`/members/${id}/status`, { status }),
  memberships: (id) => api.get(`/members/${id}/memberships`),
}

export const plansApi = {
  list: (activeOnly) => api.get('/membership-plans', { params: activeOnly ? { activeOnly: true } : {} }),
  create: (b) => api.post('/membership-plans', b),
  update: (id, b) => api.put(`/membership-plans/${id}`, b),
  setActive: (id, active) => api.patch(`/membership-plans/${id}/status`, { active }),
}

export const membershipsApi = {
  list: (params) => api.get('/memberships', { params }),
  expiring: (days = 7) => api.get('/memberships/expiring', { params: { days } }),
  pending: () => api.get('/memberships/pending'),
  assign: (b) => api.post('/memberships', b),
  renew: (id, body) => api.post(`/memberships/${id}/renew`, body || {}),
  setStatus: (id, status) => api.patch(`/memberships/${id}/status`, { status }),
}

export const paymentsApi = {
  list: (params) => api.get('/payments', { params }),
  collect: (b) => api.post('/payments', b),
  refund: (id, b) => api.post(`/payments/${id}/refund`, b),
  receiptPdf: (id) => api.get(`/payments/${id}/receipt.pdf`, { responseType: 'blob' }),
}

export const settingsApi = {
  get: () => api.get('/settings'),
  update: (b) => api.put('/settings', b),
  uploadQr: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return api.post('/settings/upi-qr', fd)
  },
  qr: () => api.get('/settings/upi-qr', { responseType: 'blob' }),
}

export const attendanceApi = {
  checkIn: (memberCode) => api.post('/attendance/check-in', { memberCode }),
  checkOut: (memberCode) => api.post('/attendance/check-out', { memberCode }),
  today: () => api.get('/attendance/today'),
  inside: () => api.get('/attendance/inside'),
  forMember: (memberId) => api.get(`/attendance/member/${memberId}`),
}

export const notificationsApi = {
  list: (params) => api.get('/notifications', { params }),
  unread: () => api.get('/notifications/unread-count'),
  read: (id) => api.patch(`/notifications/${id}/read`),
  readAll: () => api.post('/notifications/read-all'),
}

export const staffApi = {
  list: () => api.get('/staff'),
  create: (b) => api.post('/staff', b),
  update: (id, b) => api.put(`/staff/${id}`, b),
  setActive: (id, active) => api.patch(`/staff/${id}/status`, { active }),
}

export const expensesApi = {
  list: (params) => api.get('/expenses', { params }),
  create: (b) => api.post('/expenses', b),
  remove: (id) => api.delete(`/expenses/${id}`),
}

export const reportsApi = {
  monthly: (months = 6) => api.get('/reports/monthly-revenue', { params: { months } }),
  summary: (params) => api.get('/reports/summary', { params }),
  methods: () => api.get('/reports/payment-methods'),
  plans: () => api.get('/reports/plan-distribution'),
  exportCsv: (params) => api.get('/reports/export/payments.csv', { params, responseType: 'blob' }),
}

export const auditApi = { list: (params) => api.get('/audit-logs', { params }) }
