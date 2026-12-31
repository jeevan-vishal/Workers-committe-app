import { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Camera, Check, Pencil, X } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'
import PhotoAdjuster from '../components/PhotoAdjuster'

const DEPARTMENTS = ['Management', 'IT', 'Production', 'HR', 'Finance', 'Maintenance', 'Quality', 'Other']

export default function Settings() {
  const { t, i18n } = useTranslation()
  const { member, signOut, theme, setTheme, refreshMember } = useAuth()
  const fileRef = useRef(null)
  const [photo, setPhoto] = useState(member?.profilePhotoUrl || '')
  const [pendingFile, setPendingFile] = useState(null)
  const [uploading, setUploading] = useState(false)
  const [msg, setMsg] = useState('')
  const [isError, setIsError] = useState(false)
  const [profile, setProfile] = useState(null)
  const [editing, setEditing] = useState(false)
  const [form, setForm] = useState({ fullName: '', email: '', phoneNumber: '', dateOfBirth: '', department: '', otherDepartment: '' })
  const [saving, setSaving] = useState(false)

  const p = profile || member || {}

  useEffect(() => {
    setPhoto(member?.profilePhotoUrl || '')
  }, [member?.profilePhotoUrl])

  useEffect(() => {
    api.getMyProfile().then(setProfile).catch(() => {})
  }, [])

  function onPick(e) {
    const file = e.target.files?.[0]
    if (!file) return
    setMsg(''); setIsError(false)
    setPendingFile(file)
    e.target.value = ''
  }

  async function saveAdjustedPhoto(blob) {
    setUploading(true); setMsg('')
    try {
      const fd = new FormData()
      fd.append('file', new File([blob], 'profile-photo.jpg', { type: 'image/jpeg' }))
      const result = await api.uploadPhoto(fd)
      const url = result.photo_url || ''
      setPhoto(url)
      setProfile((prev) => (prev ? { ...prev, profilePhotoUrl: url } : prev))
      await refreshMember()
      setPendingFile(null)
      setMsg(t('photo_updated')); setIsError(false)
    } catch (err) {
      setMsg(err.message); setIsError(true)
    } finally {
      setUploading(false)
    }
  }

  async function removePhoto() {
    setUploading(true); setMsg('')
    try {
      await api.updateMyProfile({ profilePhotoUrl: '' })
      setPhoto('')
      setProfile((prev) => (prev ? { ...prev, profilePhotoUrl: '' } : prev))
      await refreshMember()
      setMsg('Photo removed'); setIsError(false)
    } catch (err) {
      setMsg(err.message); setIsError(true)
    } finally {
      setUploading(false)
    }
  }

  function startEdit() {
    const dept = p.department || ''
    setForm({
      fullName: p.fullName || '',
      email: p.email || '',
      phoneNumber: p.phoneNumber || '',
      dateOfBirth: p.dateOfBirth || '',
      department: DEPARTMENTS.includes(dept) ? dept : 'Other',
      otherDepartment: (dept && !DEPARTMENTS.includes(dept)) ? dept : '',
    })
    setEditing(true); setMsg('')
  }

  async function save(e) {
    e.preventDefault()
    if (!form.fullName.trim()) return
    setSaving(true); setMsg('')
    try {
      const updated = await api.updateMyProfile({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        phoneNumber: form.phoneNumber || null,
        dateOfBirth: form.dateOfBirth || null,
        department: form.department === 'Other' ? (form.otherDepartment || '').trim() : form.department,
      })
      setProfile(updated)
      await refreshMember()
      setEditing(false)
      setMsg(t('profile_updated')); setIsError(false)
    } catch (err) {
      setMsg(err.message); setIsError(true)
    } finally {
      setSaving(false)
    }
  }

  function formatDob(value) {
    if (!value) return ''
    const d = new Date(value)
    if (isNaN(d.getTime())) return value
    return d.toLocaleDateString(undefined, { year: 'numeric', month: 'long', day: 'numeric' })
  }

  function changeLanguage(lang) {
    i18n.changeLanguage(lang)
    localStorage.setItem('lang', lang)
  }

  return (
<div className="app-shell">
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'flex-start', gap: 12 }}>
          <div style={{
            width: 60, height: 60, borderRadius: '50%', background: 'var(--color-avatar-bg)',
            color: 'var(--color-avatar-fg)', display: 'flex', alignItems: 'center', justifyContent: 'center',
            fontWeight: 700, fontSize: 22, overflow: 'hidden', flexShrink: 0,
          }}>
            {photo ? <img src={photo} alt="" style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
              : p.fullName?.[0]}
          </div>

          <div style={{ flex: 1, minWidth: 0 }}>
            <strong style={{ fontSize: 15 }}>{p.fullName}</strong>
            <p style={{ fontSize: 12, color: 'var(--color-text-muted)', margin: '2px 0 6px' }}>
              {[p.employeeId, p.department, p.role].filter(Boolean).join(' · ')}
            </p>
            <p style={{ fontSize: 12, color: 'var(--color-text-muted)', margin: '2px 0' }}>
              {t('date_of_birth')}: <strong style={{ color: 'var(--color-text)' }}>{formatDob(p.dateOfBirth) || '—'}</strong>
            </p>
            <p style={{ fontSize: 12, color: 'var(--color-text-muted)', margin: '2px 0' }}>
              {t('email')}: <strong style={{ color: 'var(--color-text)' }}>{p.email || '—'}</strong>
            </p>
            <p style={{ fontSize: 12, color: 'var(--color-text-muted)', margin: '2px 0' }}>
              {t('phone_number')}: <strong style={{ color: 'var(--color-text)' }}>{p.phoneNumber || '—'}</strong>
            </p>

            {editing ? (
              <form onSubmit={save} style={{ marginTop: 10 }}>
                <input className="input" placeholder={t('full_name')} value={form.fullName} required
                       onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
                  <input className="input" type="email" autoComplete="email" placeholder={t('email')} value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })} />
                <input className="input" type="tel" placeholder={t('phone_number')} value={form.phoneNumber}
                       onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })} />
                <input className="input" type="date" value={form.dateOfBirth}
                       onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })} />
                <select className="input" value={form.department}
                        onChange={(e) => setForm({ ...form, department: e.target.value })}>
                  {DEPARTMENTS.map((d) => <option key={d} value={d}>{d}</option>)}
                </select>
                {form.department === 'Other' && (
                  <input className="input" type="text" placeholder={t('other_department')} value={form.otherDepartment}
                         onChange={(e) => setForm({ ...form, otherDepartment: e.target.value })} />
                )}
                <div style={{ display: 'flex', gap: 6 }}>
                  <button type="submit" className="btn btn-primary" disabled={saving}>
                    <Check size={14} /> {saving ? '...' : t('save')}
                  </button>
                  <button type="button" className="btn btn-outline" onClick={() => setEditing(false)}>
                    <X size={14} /> {t('cancel')}
                  </button>
                </div>
              </form>
            ) : (
              <button className="btn btn-outline" style={{ marginTop: 10, fontSize: 13, padding: '8px 12px' }}
                      onClick={startEdit}>
                <Pencil size={13} /> {t('edit_profile')}
              </button>
            )}
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 8, flexShrink: 0, alignItems: 'stretch' }}>
            <input ref={fileRef} type="file" accept="image/*" hidden onChange={onPick} />
            <button className="btn btn-outline" style={{ fontSize: 12, padding: '6px 10px' }}
                    disabled={uploading} onClick={() => fileRef.current?.click()}>
              <Camera size={14} /> {uploading ? '...' : 'Change / Adjust Photo'}
            </button>
            {photo && (
              <button className="btn btn-outline" style={{ fontSize: 11, padding: '4px 8px', color: 'var(--color-danger)' }}
                      disabled={uploading} onClick={removePhoto}>
                Remove photo
              </button>
            )}
          </div>
        </div>
      </div>
      {pendingFile && (
        <PhotoAdjuster
          file={pendingFile}
          saving={uploading}
          onCancel={() => setPendingFile(null)}
          onSave={saveAdjustedPhoto}
        />
      )}
      {msg && <p style={{ color: isError ? 'var(--color-danger)' : 'var(--color-primary)', fontSize: 13, padding: '0 16px' }}>{msg}</p>}

      <div className="card">
        <p style={{ fontSize: 13, fontWeight: 600, marginBottom: 8 }}>{t('language')}</p>
        <div style={{ display: 'flex', gap: 8 }}>
          <button className={`btn ${i18n.language === 'en' ? 'btn-primary' : 'btn-outline'}`} onClick={() => changeLanguage('en')}>English</button>
          <button className={`btn ${i18n.language === 'ta' ? 'btn-primary' : 'btn-outline'}`} onClick={() => changeLanguage('ta')}>தமிழ்</button>
        </div>
      </div>

      <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <p style={{ fontSize: 13, fontWeight: 600, margin: 0 }}>{t('dark_mode')}</p>
        <button className={`btn ${theme === 'dark' ? 'btn-primary' : 'btn-outline'}`}
                onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}>
          {theme === 'dark' ? 'On' : 'Off'}
        </button>
      </div>

      <div className="card">
        <button className="btn btn-outline btn-block" onClick={signOut} style={{ color: 'var(--color-danger)' }}>
          Sign Out
        </button>
      </div>
    </div>
  )
}