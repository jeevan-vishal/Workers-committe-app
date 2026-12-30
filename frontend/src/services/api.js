import { supabase } from './supabase'

const API_BASE = import.meta.env.VITE_API_BASE_URL || ''

async function authHeader() {
  let token = null
  try {
    const { data } = await supabase.auth.getSession()
    token = data?.session?.access_token || null
  } catch {
    token = null
  }
  if (!token) {
    try {
      const raw = JSON.parse(localStorage.getItem('workers_committee_session'))
      token = raw?.access_token || null
    } catch {
      token = null
    }
  }
  return token ? { Authorization: `Bearer ${token}` } : {}
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

async function request(path, { method = 'GET', body, isForm = false } = {}) {
  const headers = await authHeader()
  if (!isForm) headers['Content-Type'] = 'application/json'
  const url = API_BASE + (path.startsWith('/api') ? path : `/api${path}`)

  const delays = [0, 4000, 7000]
  let lastError = null

  for (let attempt = 0; attempt < delays.length; attempt++) {
    if (delays[attempt] > 0) await sleep(delays[attempt])
    try {
      const res = await fetch(url, {
        method,
        headers,
        body: isForm ? body : body ? JSON.stringify(body) : undefined,
      })

      if (!res.ok) {
        const err = await res.json().catch(() => ({}))
        let message = err.detail || err.message || ''
        if (!message || message === 'Forbidden' || message === 'Unauthorized') {
          if (res.status === 401 || res.status === 403) {
            message = headers.Authorization
              ? 'Access denied (no permission for this action). If you are an admin, please log out and log in again.'
              : 'Session expired or not logged in. Please log in again.'
          } else if (res.status >= 500) {
            message = 'Server error, please try again in a moment.'
          } else {
            message = res.statusText || `Request failed (HTTP ${res.status})`
          }
        }
        const e = new Error(message)
        e.status = res.status
        if ([502, 503, 504].includes(res.status) && attempt < delays.length - 1) {
          lastError = e
          continue
        }
        if ([502, 503, 504].includes(res.status)) e.serverWaking = true
        throw e
      }

      const contentType = res.headers.get('content-type') || ''
      if (contentType.includes('application/json')) return await res.json()
      return await res.blob()
    } catch (err) {
      if (err instanceof TypeError) {
        err.serverWaking = true
        lastError = err
        if (attempt < delays.length - 1) continue
      }
      throw err
    }
  }

  if (lastError) throw lastError
  throw new Error('Request failed')
}

export const api = {
  warmUp: () =>
    fetch(`${API_BASE}/api/health`, { cache: 'no-store' }).catch(() => {}),
  loginEmployeeId: (employeeId, password) =>
    request('/members/login', { method: 'POST', body: { employeeId, password } }),
  requestOtp: (phone) => request('/auth/login/otp/request', { method: 'POST', body: { phone } }),
  verifyOtp: (phone, token) =>
    request('/auth/login/otp/verify', { method: 'POST', body: { phone, token } }),
  requestPasswordReset: (email) =>
    request('/auth/reset-password', { method: 'POST', body: { email } }),
  confirmPasswordReset: (payload) =>
    request('/auth/reset-password/confirm', { method: 'POST', body: payload }),

  getMembers: (params = '') => request(`/members${params}`),
  getMember: (employeeId) => request(`/members/${employeeId}`),
  getMyProfile: () => request('/members/profile'),
  updateMyProfile: (payload) => request('/members/profile', { method: 'PUT', body: payload }),
  selfRegister: (payload) => request('/members/register', { method: 'POST', body: payload }),
  addMember: (payload) => request('/members/admin-register', { method: 'POST', body: payload }),
  uploadPhoto: (formData) => request('/members/photo', { method: 'POST', body: formData, isForm: true }),

  getAnnouncements: (category = '') =>
    request(`/announcements${category ? `?category=${category}` : ''}`),
  publishAnnouncement: (payload) =>
    request('/announcements', { method: 'POST', body: payload }),
  deactivateAnnouncement: (id) =>
    request(`/announcements/${id}/deactivate`, { method: 'PATCH' }),
  deleteAnnouncement: (id) =>
    request(`/announcements/${id}`, { method: 'DELETE' }),

  registerComplaint: (payload) => request('/complaints', { method: 'POST', body: payload }),
  myComplaints: () => request('/complaints/my'),
  allComplaints: (status = '') => request(`/complaints${status ? `?status=${status}` : ''}`),
  updateComplaintStatus: (id, payload) =>
    request(`/complaints/${id}/status`, { method: 'PATCH', body: payload }),
  deleteComplaint: (id) =>
    request(`/complaints/${id}`, { method: 'DELETE' }),

  getMeetings: () => request('/meetings/upcoming'),
  createMeeting: (payload) => request('/meetings', { method: 'POST', body: payload }),
  deleteMeeting: (id) => request(`/meetings/${id}`, { method: 'DELETE' }),

  getDocuments: (params = '') => request(`/documents${params}`),
  uploadDocument: (formData) => request('/documents', { method: 'POST', body: formData, isForm: true }),
  deleteDocument: (id) => request(`/documents/${id}`, { method: 'DELETE' }),

  getAttendanceSession: () => request('/attendance/session'),
  openAttendanceSession: () => request('/attendance/session/open', { method: 'POST', body: {} }),
  closeAttendanceSession: () => request('/attendance/session/close', { method: 'POST', body: {} }),
  checkInAttendance: (payload) => request('/attendance/check-in', { method: 'POST', body: payload }),
  markHostAttendance: () => request('/attendance/host-check-in', { method: 'POST', body: {} }),
  removeAttendance: (id) => request(`/attendance/${id}`, { method: 'DELETE' }),

  getTransactions: (params = '') => request(`/finance${params}`),
  recordTransaction: (payload) => request('/finance', { method: 'POST', body: payload }),

  getUpcomingEvents: () => request('/events/upcoming'),
  getDashboardSummary: () => request('/dashboard/summary'),

  getDiscussions: () => request('/discussions'),
  createDiscussion: (payload) => request('/discussions', { method: 'POST', body: payload }),
  updateDiscussion: (id, payload) => request(`/discussions/${id}`, { method: 'PUT', body: payload }),
  deleteDiscussion: (id) => request(`/discussions/${id}`, { method: 'DELETE' }),
  addDiscussionMessage: (id, payload) =>
    request(`/discussions/${id}/messages`, { method: 'POST', body: payload }),
  updateDiscussionMessage: (discussionId, messageId, payload) =>
    request(`/discussions/${discussionId}/messages/${messageId}`, { method: 'PUT', body: payload }),
  deleteDiscussionMessage: (discussionId, messageId) =>
    request(`/discussions/${discussionId}/messages/${messageId}`, { method: 'DELETE' }),

  getBirthdaysToday: () => request('/members/birthdays-today'),
  sendBirthdayEmailsNow: () => request('/admin/birthday-emails/send-today', { method: 'POST', body: {} }),
  updateMemberRole: (id, role) => request(`/members/${id}/role`, { method: 'PATCH', body: { role } }),
  updateMemberCommitteeRole: (id, committeeRole) =>
    request(`/members/${id}/committee-role`, { method: 'PATCH', body: { committeeRole } }),
  removeMember: (id) => request(`/members/${id}`, { method: 'DELETE' }),

  myLeaves: () => request('/leave/my'),
  allLeaves: (status = '') => request(`/leave${status ? `?status=${status}` : ''}`),
  requestLeave: (payload) => request('/leave', { method: 'POST', body: payload }),
  updateLeaveStatus: (id, payload) => request(`/leave/${id}/status`, { method: 'PATCH', body: payload }),

  getFinanceSummary: () => request('/finance/summary'),
  getUpiInfo: () => request('/finance/upi'),
  exportExcel: () => request('/finance/export/excel'),
  exportPdf: () => request('/finance/export/pdf'),

  submitLoanApplication: (payload) => request('/loans', { method: 'POST', body: payload }),
  myLoanApplications: () => request('/loans/my'),
  loanApprovals: () => request('/loans/approvals'),
  reviewLoanApplication: (id, payload) => request(`/loans/${id}/review`, { method: 'PATCH', body: payload }),
  loanRecords: () => request('/loans/records'),
  deleteLoan: (id) => request(`/loans/${id}`, { method: 'DELETE' }),
  myLoanNotifications: () => request('/loans/notifications'),
  unreadLoanNotificationCount: () => request('/loans/notifications/count'),
  markLoanNotificationRead: (id) => request(`/loans/notifications/${id}/read`, { method: 'POST' }),
}
