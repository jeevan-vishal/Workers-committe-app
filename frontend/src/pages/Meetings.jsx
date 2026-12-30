import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'
import BulkDeleteBar, { useBulkDelete } from '../components/BulkDeleteBar'

export default function Meetings() {
  const { t } = useTranslation()
  const { member } = useAuth()
  const isAdmin = ['ADMIN', 'SUPER_ADMIN'].includes(member?.role)
  const [meetings, setMeetings] = useState([])
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState({ title: '', agenda: '', location: '', meeting_date: '' })
  const [msg, setMsg] = useState('')
  const [isError, setIsError] = useState(false)

  const load = () => api.getMeetings().then((list) => setMeetings(Array.isArray(list) ? list : []))
  const bulk = useBulkDelete(isAdmin ? meetings : [])
  useEffect(() => { load().catch((err) => { setMsg(err.message); setIsError(true) }) }, [])

  async function submit(e) {
    e.preventDefault()
    setMsg('')
    try {
      await api.createMeeting({
        title: form.title,
        description: form.agenda,
        venue: form.location,
        meetingDate: form.meeting_date,
      })
      setShowForm(false)
      setForm({ title: '', agenda: '', location: '', meeting_date: '' })
      setMsg(t('meeting_created')); setIsError(false)
      load()
    } catch (err) {
      setMsg(err.message); setIsError(true)
    }
  }

  async function remove(m) {
    if (!window.confirm(`${t('meeting_remove_confirm')} "${m.title}"?`)) return
    setMsg('')
    try {
      await api.deleteMeeting(m.id)
      bulk.drop(m.id)
      load()
    } catch (err) {
      setMsg(err.message); setIsError(true)
    }
  }

  async function removeSelectedMeetings() {
    const res = await bulk.removeSelected({
      itemNoun: 'meetings',
      deleteFn: (id) => api.deleteMeeting(id),
      reload: () => load(),
    })
    if (res) {
      if (res.failed > 0) {
        setMsg(`Deleted ${res.deleted} of ${res.total} meetings. ${res.failed} could not be deleted.`); setIsError(true)
      } else {
        setMsg(`${res.deleted} meeting(s) removed`); setIsError(false)
      }
    }
  }

  return (
    <div className="app-shell">

      {isAdmin && (
        <div className="card">
          <button className="btn btn-accent btn-block" onClick={() => { setShowForm(!showForm); setMsg('') }}>
            {showForm ? t('cancel') : '+ ' + t('schedule_meeting')}
          </button>
          {showForm && (
            <form onSubmit={submit} style={{ marginTop: 12 }}>
              <input className="input" placeholder={t('meeting_title')} required
                     value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
              <input className="input" placeholder={t('meeting_location')} value={form.location}
                     onChange={(e) => setForm({ ...form, location: e.target.value })} />
              <input className="input" type="datetime-local" required value={form.meeting_date}
                     onChange={(e) => setForm({ ...form, meeting_date: e.target.value })} />
              <textarea className="input" rows={3} placeholder={t('meeting_agenda')} value={form.agenda}
                        onChange={(e) => setForm({ ...form, agenda: e.target.value })} />
              <button className="btn btn-primary btn-block">{t('create_meeting')}</button>
            </form>
          )}
        </div>
      )}

      {msg && <p style={{ color: isError ? 'var(--color-danger)' : 'var(--color-primary)', fontSize: 13, padding: '12px 16px 0', textAlign: 'center' }}>{msg}</p>}

      {meetings.length === 0 && !showForm && (
        <p style={{ padding: '12px 16px', fontSize: 13, color: 'var(--color-text-muted)' }}>{t('no_meetings')}</p>
      )}

      {isAdmin && meetings.length > 0 && (
        <BulkDeleteBar
          total={meetings.length}
          selectedCount={bulk.selectedCount}
          allSelected={bulk.allSelected}
          deleting={bulk.deleting}
          onToggleAll={bulk.toggleAll}
          onDelete={removeSelectedMeetings}
        />
      )}

      {meetings.map((m) => (
        <div key={m.id} className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10, ...(bulk.selectedIds.has(m.id) ? { outline: '2px solid var(--color-primary)' } : {}) }}>
          {isAdmin && (
            <input
              type="checkbox"
              checked={bulk.selectedIds.has(m.id)}
              onChange={() => bulk.toggleOne(m.id)}
              aria-label={`Select meeting ${m.title}`}
              title="Select meeting"
              disabled={bulk.deleting}
              style={{ marginTop: 3, flexShrink: 0 }}
            />
          )}
          <div style={{ flex: 1, minWidth: 0 }}>
            <strong style={{ fontSize: 15 }}>{m.title}</strong>
            <p style={{ fontSize: 13, color: 'var(--color-text-muted)' }}>
              {new Date(m.meetingDate).toLocaleString(undefined, {
                day: '2-digit', month: '2-digit', year: 'numeric',
                hour: 'numeric', minute: '2-digit',
              })} {m.venue ? `· ${m.venue}` : ''}
            </p>
            {m.description && <p style={{ fontSize: 13 }}>{m.description}</p>}
          </div>
          {isAdmin && (
            <button className="btn btn-outline" style={{ color: 'var(--color-danger)', fontSize: 12, padding: '6px 10px', flexShrink: 0 }}
                    onClick={() => remove(m)}>
              {t('remove_meeting')}
            </button>
          )}
        </div>
      ))}
    </div>
  )
}