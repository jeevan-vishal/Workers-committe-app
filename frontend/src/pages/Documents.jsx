import { useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { FileText, Download, Trash2, Upload } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'
import BulkDeleteBar, { useBulkDelete } from '../components/BulkDeleteBar'

const CATEGORIES = [
  { value: '', label: 'All' },
  { value: 'circular', label: 'Circulars' },
  { value: 'policy', label: 'Policies' },
  // { value: 'minutes', label: 'Meeting Minutes' },
  { value: 'general', label: 'General' },
]

export default function Documents() {
  const { t } = useTranslation()
  const { member } = useAuth()
  const isAdmin = ['ADMIN', 'SUPER_ADMIN'].includes(member?.role)
  const [params] = useSearchParams()
  const [category, setCategory] = useState(params.get('category') || '')
  const [search, setSearch] = useState('')
  const [docs, setDocs] = useState([])
  const [showUpload, setShowUpload] = useState(false)
  const [msg, setMsg] = useState('')
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ title: '', description: '', category: 'circular' })
  const fileRef = useRef(null)

  const load = () => {
    const qs = new URLSearchParams()
    if (category) qs.set('category', category)
    if (search) qs.set('search', search)
    return api.getDocuments(`?${qs.toString()}`).then((list) =>
      setDocs(list.filter((d) => d.category !== 'LABOUR_LAW'))
    )
  }
  const bulk = useBulkDelete(isAdmin ? docs : [])

  useEffect(() => {
    load()
  }, [category, search])

  async function upload(e) {
    e.preventDefault()
    const file = fileRef.current?.files?.[0]
    if (!file) { setMsg('Please choose a file'); return }
    setMsg(''); setSaving(true)
    try {
      const fd = new FormData()
      fd.append('title', form.title)
      fd.append('description', form.description)
      fd.append('category', form.category)
      fd.append('file', file)
      await api.uploadDocument(fd)
      setForm({ title: '', description: '', category: 'circular' })
      fileRef.current.value = ''
      setShowUpload(false)
      load()
    } catch (err) {
      setMsg(err.message)
    } finally {
      setSaving(false)
    }
  }

  async function removeDoc(d) {
    if (!window.confirm(`Delete "${d.title}"?`)) return
    try {
      await api.deleteDocument(d.id)
      bulk.drop(d.id)
      load()
    } catch (err) {
      setMsg(err.message)
    }
  }

  async function removeSelectedDocs() {
    const res = await bulk.removeSelected({
      itemNoun: 'documents',
      deleteFn: (id) => api.deleteDocument(id),
      reload: () => load(),
    })
    if (res && res.failed > 0) setMsg(`Deleted ${res.deleted} of ${res.total} documents. ${res.failed} could not be deleted.`)
  }

  async function downloadDoc(d) {
    setMsg('')
    try {
      const path = d.fileUrl || d.documentUrl
      if (!path) throw new Error('File not available for this document')
      const base = import.meta.env.VITE_API_BASE_URL || ''
      const res = await fetch(base + path)
      if (!res.ok) throw new Error('Download failed')
      const blob = await res.blob()
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = path.split('/').pop() || `${d.title || 'document'}.pdf`
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(url)
    } catch (err) {
      setMsg(err.message)
    }
  }

  return (
    <div className="app-shell">
      {isAdmin && (
        <div className="card">
          <button className="btn btn-accent btn-block" onClick={() => setShowUpload(!showUpload)}>
            <Upload size={15} /> {showUpload ? 'Cancel' : '+ Upload Document'}
          </button>
          {showUpload && (
            <form onSubmit={upload} style={{ marginTop: 12 }}>
              <input className="input" placeholder="Title" required
                     value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
              <select className="input" value={form.category}
                      onChange={(e) => setForm({ ...form, category: e.target.value })}>
                <option value="circular">Circular</option>
                <option value="policy">Policy</option>
                <option value="minutes">Meeting Minutes</option>
                <option value="general">General</option>
              </select>
              <textarea className="input" rows={2} placeholder="Description (optional)"
                        value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
              <input ref={fileRef} className="input" type="file" accept=".pdf,.doc,.docx,.xls,.xlsx,.jpg,.jpeg,.png,.txt" required />
              <button className="btn btn-primary btn-block" disabled={saving}>{saving ? 'Uploading...' : 'Upload'}</button>
            </form>
          )}
          {msg && <p style={{ color: 'var(--color-danger)', fontSize: 13, marginTop: 8 }}>{msg}</p>}
        </div>
      )}

      <div className="card">
        <input className="input" placeholder="Search documents..." value={search}
               onChange={(e) => setSearch(e.target.value)} />
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {CATEGORIES.map((c) => (
            <button key={c.value}
                    className={`btn ${category === c.value ? 'btn-primary' : 'btn-outline'}`}
                    style={{ fontSize: 12, padding: '6px 12px' }}
                    onClick={() => setCategory(c.value)}>
              {c.label}
            </button>
          ))}
        </div>
      </div>

      {isAdmin && docs.length > 0 && (
        <BulkDeleteBar
          total={docs.length}
          selectedCount={bulk.selectedCount}
          allSelected={bulk.allSelected}
          deleting={bulk.deleting}
          onToggleAll={bulk.toggleAll}
          onDelete={removeSelectedDocs}
        />
      )}

      {docs.map((d) => (
        <div key={d.id} className="card" style={{ display: 'flex', alignItems: 'center', gap: 12, ...(bulk.selectedIds.has(d.id) ? { outline: '2px solid var(--color-primary)' } : {}) }}>
          {isAdmin && (
            <input
              type="checkbox"
              checked={bulk.selectedIds.has(d.id)}
              onChange={() => bulk.toggleOne(d.id)}
              aria-label={`Select document ${d.title}`}
              title="Select document"
              disabled={bulk.deleting}
              style={{ flexShrink: 0 }}
            />
          )}
          <a href={d.fileUrl || d.documentUrl} target="_blank" rel="noreferrer"
             style={{ display: 'flex', alignItems: 'center', gap: 12, flex: 1, textDecoration: 'none' }}>
            <FileText size={22} color="var(--color-primary)" />
            <div style={{ flex: 1 }}>
              <strong style={{ fontSize: 14, color: 'var(--color-text)' }}>{d.title}</strong>
              <p style={{ fontSize: 12, color: 'var(--color-text-muted)', margin: '2px 0 0' }}>
                {d.category.replace('_', ' ')} · {d.fileSizeKb || 0} KB · {d.uploadedByEmployeeName || ''}
              </p>
            </div>
          </a>
          <button className="btn btn-outline" style={{ fontSize: 11, padding: '4px 8px' }} title="Download"
                  onClick={() => downloadDoc(d)}>
            <Download size={18} />
          </button>
          {isAdmin && (
            <button className="btn btn-outline" style={{ fontSize: 11, padding: '4px 8px', color: 'var(--color-danger)' }}
                    onClick={() => removeDoc(d)} title="Delete document">
              <Trash2 size={13} />
            </button>
          )}
        </div>
      ))}
    </div>
  )
}