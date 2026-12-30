import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Trash2 } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'

export default function Announcements() {
  const { t } = useTranslation()
  const { member } = useAuth()
  const isAdmin = ['ADMIN', 'SUPER_ADMIN'].includes(member?.role)
  const [list, setList] = useState([])
  const [showForm, setShowForm] = useState(false)
  const [msg, setMsg] = useState('')
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ title: '', body: '', category: 'general' })
  const [wishes, setWishes] = useState({ birthdays: [], anniversaries: [] })
  const hasCelebrations = wishes.birthdays.length > 0 || wishes.anniversaries.length > 0

  const roleLabel = (m) =>
    m.committee_role
      ? t(m.committee_role.toLowerCase())
      : m.role === 'ADMIN'
        ? t('admin_role')
        : t('member_role')

  const load = () => api.getAnnouncements().then(setList)
  useEffect(() => { load(); api.getBirthdaysToday().then(setWishes).catch(() => {}) }, [])

  async function submit(e) {
    e.preventDefault()
    setMsg(''); setSaving(true)
    try {
      await api.publishAnnouncement({ title: form.title, content: form.body, category: form.category })
      setForm({ title: '', body: '', category: 'general' })
      setShowForm(false)
      load()
    } catch (err) {
      setMsg(err.message || 'Could not publish announcement')
    } finally {
      setSaving(false)
    }
  }

  async function removeAnnouncement(a) {
    if (!window.confirm(`Delete "${a.title}"?`)) return
    try {
      await api.deleteAnnouncement(a.id)
      load()
    } catch (err) {
      window.alert(err.message)
    }
  }

  return (
<div className="app-shell">
      {isAdmin && (
        <div className="card">
          <button className="btn btn-accent btn-block" onClick={() => setShowForm(!showForm)}>
            {showForm ? 'Cancel' : '+ Publish Announcement'}
          </button>
          {msg && <p style={{ color: 'var(--color-danger)', fontSize: 13, marginTop: 8 }}>{msg}</p>}
          {showForm && (
            <form onSubmit={submit} style={{ marginTop: 12 }}>
              <input className="input" placeholder="Title" required
                     value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
              <textarea className="input" placeholder="Message" rows={4} required
                        value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} />
              <select className="input" value={form.category}
                      onChange={(e) => setForm({ ...form, category: e.target.value })}>
                <option value="general">General</option>
                <option value="urgent">Urgent</option>
                <option value="event">Event</option>
                <option value="circular">Circular</option>
              </select>
              <button className="btn btn-primary btn-block" disabled={saving}>{saving ? 'Publishing...' : 'Publish & Notify'}</button>
            </form>
          )}
        </div>
      )}

      {hasCelebrations && wishes.birthdays.map((m) => (
        <div key={`bday-${m.id}`} className="card" style={{ borderLeft: '4px solid var(--color-primary)' }}>
          <span className="badge badge-in_progress">EVENT</span>
          <h3 style={{ fontSize: 15, marginTop: 8 }}>🎂 {t('birthday_wish', { role: roleLabel(m), name: m.full_name })}</h3>
          <p style={{ fontSize: 13, color: 'var(--color-text-muted)' }}>{t('today_celebrations')}</p>
        </div>
      ))}
      {hasCelebrations && wishes.anniversaries.map((m) => (
        <div key={`ann-${m.id}`} className="card" style={{ borderLeft: '4px solid var(--color-primary)' }}>
          <span className="badge badge-in_progress">EVENT</span>
          <h3 style={{ fontSize: 15, marginTop: 8 }}>💍 {t('anniversary_wish', { role: roleLabel(m), name: m.full_name })}</h3>
          <p style={{ fontSize: 13, color: 'var(--color-text-muted)' }}>{t('today_celebrations')}</p>
        </div>
      ))}

      {list.map((a) => (
        <div key={a.id} className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <span className={`badge ${a.category && a.category.toLowerCase() === 'urgent' ? 'badge-rejected' : 'badge-in_progress'}`}>{a.category}</span>
            {isAdmin && (
              <button className="btn btn-outline" style={{ fontSize: 11, padding: '4px 8px', color: 'var(--color-danger)' }}
                      onClick={() => removeAnnouncement(a)} title="Delete announcement">
                <Trash2 size={13} />
              </button>
            )}
          </div>
          <h3 style={{ fontSize: 15, marginTop: 8 }}>{a.title}</h3>
          <p style={{ fontSize: 13, color: 'var(--color-text-muted)' }}>{a.content}</p>
          <p style={{ fontSize: 11, color: 'var(--color-text-muted)' }}>{new Date(a.createdAt).toLocaleString()}</p>
        </div>
      ))}
    </div>
  )
}
