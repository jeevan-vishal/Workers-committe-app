const API_BASE = import.meta.env.VITE_API_BASE_URL || ''

async function authHeader() {
  try {
    const { data } = await import('./supabase').then(m => m.supabase.auth.getSession())
    const token = data.session?.access_token
    return token ? { Authorization: `Bearer ${token}` } : {}
  } catch {
    return {}
  }
}

async function request(path, { method = 'GET', body, isForm = false } = {}) {
  const headers = await authHeader()
  if (!isForm) headers['Content-Type'] = 'application/json'
  const url = API_BASE + (path.startsWith('/api') ? path : `/api${path}`)

  const res = await fetch(url, {
    method,
    headers,
    body: isForm ? body : body ? JSON.stringify(body) : undefined,
  })

  if (!res.ok) {
    const err = await res.json().catch(() => ({ detail: res.statusText }))
    throw new Error(err.detail || err.message || 'Request failed')
  }

  const contentType = res.headers.get('content-type') || ''
  if (contentType.includes('application/json')) return res.json()
  return res.blob()
}

export const api = {
  loginEmployeeId: (employeeId, password) =>
    request('/members/login', { method: 'POST', body: { employeeId, password } }),
  requestOtp: (phone) => request('/auth/login/otp/request', { method: 'POST', body: { phone } }),
  verifyOtp: (phone, token) =>
    request('/auth/login/otp/verify', { method: 'POST', body: { phone, token } }),
  requestPasswordReset: (body) =>
    request('/auth/reset-password', { method: 'POST', body }),
  confirmPasswordReset: (access_token, new_password) =>
    request('/auth/reset-password/confirm', { method: 'POST', body: { access_token, new_password } }),

  getMembers: (params = '') => request(`/members${params}`),
  getMember: (employeeId) => request(`/members/${employeeId}`),
  getMyProfile: () => request('/members/profile'),
  updateMyProfile: (payload) => request('/members/profile', { method: 'PUT', body: payload }),
  addMember: (payload) => request('/members/register', { method: 'POST', body: payload }),
  uploadPhoto: (formData) => request('/members/photo', { method: 'POST', body: formData, isForm: true }),

  getAnnouncements: (category = '') =>
    request(`/announcements${category ? `?category=${category}` : ''}`),
  publishAnnouncement: (payload) =>
    request('/announcements', { method: 'POST', body: payload }),
  deactivateAnnouncement: (id) =>
    request(`/announcements/${id}/deactivate`, { method: 'PATCH' }),

  registerComplaint: (payload) => request('/complaints', { method: 'POST', body: payload }),
  myComplaints: () => request('/complaints/my'),
  allComplaints: (status = '') => request(`/complaints${status ? `?status=${status}` : ''}`),
  updateComplaintStatus: (id, payload) =>
    request(`/complaints/${id}/status`, { method: 'PATCH', body: payload }),

  getMeetings: () => request('/meetings/upcoming'),
  createMeeting: (payload) => request('/meetings', { method: 'POST', body: payload }),

  getDocuments: (params = '') => request(`/documents${params}`),
  uploadDocument: (formData) => request('/documents', { method: 'POST', body: formData, isForm: true }),

  getTransactions: (params = '') => request(`/finance${params}`),
  recordTransaction: (payload) => request('/finance', { method: 'POST', body: payload }),

  getUpcomingEvents: () => request('/events/upcoming'),
  getDashboardSummary: () => request('/dashboard/summary'),

  getBirthdaysToday: () => request('/members/birthdays-today'),
  updateMemberRole: (id, role) => request(`/members/${id}/role`, { method: 'PATCH', body: { role } }),
  qrCheckIn: (token) => request('/meetings/scan', { method: 'POST', body: { qr_code_token: token } }),

  myLeaves: () => request('/leave/my'),
  allLeaves: (status = '') => request(`/leave${status ? `?status=${status}` : ''}`),
  requestLeave: (payload) => request('/leave', { method: 'POST', body: payload }),
  updateLeaveStatus: (id, payload) => request(`/leave/${id}/status`, { method: 'PATCH', body: payload }),

  getFinanceSummary: () => request('/finance/summary'),
  getUpiInfo: () => request('/finance/upi'),
  exportExcel: () => request('/finance/export/excel'),
  exportPdf: () => request('/finance/export/pdf'),
}
