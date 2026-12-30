import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Trash2 } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'
import BulkDeleteBar, { useBulkDelete } from '../components/BulkDeleteBar'

const CATEGORIES = ['Safety', 'Wages', 'Harassment', 'Facilities', 'Other']
const TAB_KEY = 'complaints_active_tab'

export default function Complaints() {
  const { t } = useTranslation()
  const { member } = useAuth()
  const isAdmin = ['ADMIN', 'SUPER_ADMIN'].includes(member?.role)
  const [tab, setTabState] = useState(() => {
    const saved = sessionStorage.getItem(TAB_KEY)
    return ['new', 'mine', 'admin'].includes(saved) ? saved : 'new'
  })
  const [mine, setMine] = useState([])
  const [all, setAll] = useState([])
  const [loadingMine, setLoadingMine] = useState(true)
  const [loadingAll, setLoadingAll] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [form, setForm] = useState({ category: CATEGORIES[0], subject: '', description: '', is_anonymous: false })

  function setTab(next) {
    setTabState(next)
    sessionStorage.setItem(TAB_KEY, next)
  }

  const loadMine = async () => {
    setLoadingMine(true)
    try {
      const list = await api.myComplaints()
      setMine(Array.isArray(list) ? list : [])
    } catch (err) {
      setError(err.message || 'Could not load your complaints')
    } finally {
      setLoadingMine(false)
    }
  }

  const loadAll = async () => {
    setLoadingAll(true)
    try {
      const list = await api.allComplaints()
      setAll(Array.isArray(list) ? list : [])
    } catch (err) {
      setError(err.message || 'Could not load all complaints')
    } finally {
      setLoadingAll(false)
    }
  }

  useEffect(() => {
    loadMine()
    if (tab === 'admin' && isAdmin) loadAll()
  }, [tab])

  useEffect(() => {
    if (isAdmin) loadAll()
    else if (tab === 'admin' && member) setTab('mine')
  }, [isAdmin, member?.id])

  const bulk = useBulkDelete(tab === 'admin' && isAdmin ? all : [])

  async function submit(e) {
    e.preventDefault()
    setError(''); setSuccess(''); setSubmitting(true)
    try {
      await api.registerComplaint({
        title: form.subject.trim() ? `[${form.category}] ${form.subject.trim()}` : form.category,
        description: form.description,
      })
      setForm({ category: CATEGORIES[0], subject: '', description: '', is_anonymous: false })
      setSuccess('Complaint submitted successfully')
      const prevTab = tab
      setTab('mine')
      if (prevTab === 'mine') await loadMine()
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  async function setStatus(id, status) {
    setError('')
    try {
      await api.updateComplaintStatus(id, { status })
      await Promise.all([loadAll(), loadMine()])
    } catch (err) {
      setError(err.message)
    }
  }

  async function removeComplaint(c) {
    if (!window.confirm(`Delete complaint #${c.id}?`)) return
    setError('')
    try {
      await api.deleteComplaint(c.id)
      bulk.drop(c.id)
      await Promise.all([loadAll(), loadMine()])
    } catch (err) {
      setError(err.message)
    }
  }

  async function removeSelectedComplaints() {
    setError('')
    const res = await bulk.removeSelected({
      itemNoun: 'complaints',
      deleteFn: (id) => api.deleteComplaint(id),
      reload: () => Promise.all([loadAll(), loadMine()]),
    })
    if (res && res.failed > 0) setError(`Deleted ${res.deleted} of ${res.total} complaints. ${res.failed} could not be deleted.`)
  }

  return (
    <div className="app-shell">

      <div style={{ display: 'flex', gap: 8, padding: '12px 16px 0', flexWrap: 'wrap' }}>
        <button className={`btn ${tab === 'new' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setTab('new')}>New</button>
        <button className={`btn ${tab === 'mine' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setTab('mine')}>{t('my_complaints')}</button>
        {isAdmin && <button className={`btn ${tab === 'admin' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setTab('admin')}>All (Admin)</button>}
      </div>

      {error && <p style={{ color: 'var(--color-danger)', fontSize: 13, padding: '12px 16px 0' }}>{error}</p>}
      {success && <p style={{ color: 'var(--color-primary)', fontSize: 13, padding: '12px 16px 0' }}>{success}</p>}

      {tab === 'new' && (
        <form className="card" onSubmit={submit}>
          <select className="input" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
            {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>
          <input className="input" placeholder="Subject" required
                 value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} />
          <textarea className="input" rows={4} placeholder="Describe the issue" required
                    value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13, marginBottom: 12 }}>
            <input type="checkbox" checked={form.is_anonymous}
                   onChange={(e) => setForm({ ...form, is_anonymous: e.target.checked })} />
            Submit anonymously
          </label>
          <button className="btn btn-accent btn-block" disabled={submitting}>{submitting ? 'Submitting...' : t('register_complaint')}</button>
        </form>
      )}

      {tab === 'mine' && loadingMine && (
        <p style={{ padding: '12px 16px', fontSize: 13, color: 'var(--color-text-muted)' }}>Loading your complaints...</p>
      )}
      {tab === 'mine' && !loadingMine && mine.length === 0 && (
        <p style={{ padding: '12px 16px', fontSize: 13, color: 'var(--color-text-muted)' }}>No complaints submitted yet.</p>
      )}
      {tab === 'mine' && mine.map((c) => (
        <div key={c.id} className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <strong style={{ fontSize: 13 }}>#{c.id}</strong>
            <span className={`badge badge-${c.status}`}>{c.status.replace('_', ' ')}</span>
          </div>
          <p style={{ fontSize: 14, margin: '6px 0 0' }}>{c.title}</p>
          <p style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>{new Date(c.createdAt).toLocaleDateString()}</p>
        </div>
      ))}

      {tab === 'admin' && isAdmin && (
        <BulkDeleteBar
          total={all.length}
          selectedCount={bulk.selectedCount}
          allSelected={bulk.allSelected}
          deleting={bulk.deleting}
          onToggleAll={bulk.toggleAll}
          onDelete={removeSelectedComplaints}
        />
      )}
      {tab === 'admin' && loadingAll && (
        <p style={{ padding: '12px 16px', fontSize: 13, color: 'var(--color-text-muted)' }}>Loading all complaints...</p>
      )}
      {tab === 'admin' && !loadingAll && all.length === 0 && (
        <p style={{ padding: '12px 16px', fontSize: 13, color: 'var(--color-text-muted)' }}>No complaints found.</p>
      )}
      {tab === 'admin' && all.map((c) => (
        <div key={c.id} className="card" style={bulk.selectedIds.has(c.id) ? { outline: '2px solid var(--color-primary)' } : undefined}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <input
                type="checkbox"
                checked={bulk.selectedIds.has(c.id)}
                onChange={() => bulk.toggleOne(c.id)}
                aria-label={`Select complaint #${c.id}`}
                title="Select complaint"
                disabled={bulk.deleting}
              />
              <strong style={{ fontSize: 13 }}>#{c.id}</strong>
              <span className={`badge badge-${c.status}`}>{c.status.replace('_', ' ')}</span>
            </div>
            <button className="btn btn-outline" style={{ fontSize: 11, padding: '4px 8px', color: 'var(--color-danger)' }}
                    onClick={() => removeComplaint(c)} title="Delete complaint" disabled={bulk.deleting}>
              <Trash2 size={13} />
            </button>
          </div>
          <p style={{ fontSize: 14, margin: '6px 0 0' }}>{c.title}</p>
          <p style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>{c.description}</p>
          <select className="input" style={{ marginTop: 8 }} value={c.status}
                  onChange={(e) => setStatus(c.id, e.target.value)} disabled={bulk.deleting}>
            {['PENDING', 'IN_PROGRESS', 'RESOLVED', 'REJECTED'].map((s) => (
              <option key={s} value={s}>{s.replace('_', ' ')}</option>
            ))}
          </select>
        </div>
      ))}
    </div>
  )
}
