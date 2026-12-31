import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import {
  ArrowDown, CalendarDays, CalendarOff, Calculator, FileWarning, FolderOpen, HandCoins,
  LayoutGrid, Mail, Megaphone, Pencil, Scale, Users, Vote, X,
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'
function AvatarBadge({ src, name, alt = '' }) {
  const initial = (name || '').trim().charAt(0).toUpperCase() || '?'
  return (
    <span className="hier-photo" style={{ position: 'relative', overflow: 'hidden' }}>
      <span>{initial}</span>
      {src && (
        <img
          src={src}
          alt={alt}
          onError={(e) => { e.currentTarget.style.display = 'none' }}
          style={{ position: 'absolute', inset: 0, width: '100%', height: '100%', borderRadius: '50%', objectFit: 'cover' }}
        />
      )}
    </span>
  )
}

const QUICK = [
  { key: 'announcements', icon: Megaphone, to: '/announcements' },
  { key: 'members', icon: Users, to: '/members' },
  { key: 'complaints', icon: FileWarning, to: '/complaints' },
  { key: 'meetings', icon: CalendarDays, to: '/meetings' },
  { key: 'documents', icon: FolderOpen, to: '/documents' },
  { key: 'labour_laws', icon: Scale, to: '/labour-laws' },
  { key: 'leave', icon: CalendarOff, to: '/leave' },
  { key: 'polls', icon: Vote, to: '/polls' },
  { key: 'loan_application', icon: HandCoins, to: '/loan-application' },
  { key: 'calculators', icon: Calculator, to: '/calculators' },
]

const COMMITTEE_ROLES = [
  { key: 'PRESIDENT', labelKey: 'president' },
  { key: 'SECRETARY', labelKey: 'secretary' },
  { key: 'TREASURER', labelKey: 'treasurer' },
  { key: 'VICE_PRESIDENT', labelKey: 'vice_president' },
  { key: 'JOINT_PRESIDENT', labelKey: 'joint_president' },
  { key: 'DEPUTY_SECRETARY', labelKey: 'deputy_secretary' },
  { key: 'JOINT_SECRETARY', labelKey: 'joint_secretary' },
]

const ROLE_BADGE = {
  PRESIDENT: 'role-president',
  SECRETARY: 'role-secretary',
  TREASURER: 'role-treasurer',
  VICE_PRESIDENT: 'role-vice-president',
  JOINT_PRESIDENT: 'role-joint-president',
  DEPUTY_SECRETARY: 'role-deputy-secretary',
  JOINT_SECRETARY: 'role-joint-secretary',
}

export default function Dashboard() {
  const { t, i18n } = useTranslation()
  const { member } = useAuth()
  const navigate = useNavigate()
  const [wishes, setWishes] = useState({ birthdays: [], anniversaries: [] })
  const [announcements, setAnnouncements] = useState([])
  const [officers, setOfficers] = useState([])
  const [summary, setSummary] = useState({ totalMembers: 0, activeAnnouncements: 0, pendingComplaints: 0, upcomingMeetings: 0 })
  const [birthdayEmailStatus, setBirthdayEmailStatus] = useState('')
  const [sendingBirthdayEmails, setSendingBirthdayEmails] = useState(false)
  const [members, setMembers] = useState([])
  const [showEdit, setShowEdit] = useState(false)
  const [editing, setEditing] = useState({})
  const hasCelebrations = wishes.birthdays.length > 0 || wishes.anniversaries.length > 0
  const isAdmin = ['ADMIN', 'SUPER_ADMIN'].includes(member?.role)
  const today = new Intl.DateTimeFormat(i18n.resolvedLanguage || i18n.language, {
    weekday: 'long', day: 'numeric', month: 'long', year: 'numeric',
  }).format(new Date())
  const roleLabel = (m) =>
    (m.committeeRole || m.committee_role)
      ? t((m.committeeRole || m.committee_role).toLowerCase())
      : m.role === 'ADMIN'
        ? t('admin_role')
        : t('member_role')

  const buildOfficers = (list) =>
    COMMITTEE_ROLES.map((r) => ({ key: r.key, label: t(r.labelKey), member: list.find((m) => m.committeeRole === r.key) || null }))

  useEffect(() => {
    api.getBirthdaysToday().then(setWishes).catch(() => {})
    api.getAnnouncements().then((list) => setAnnouncements(list.slice(0, 4))).catch(() => {})
    api.getDashboardSummary().then(setSummary).catch(() => {})
    api.getMembers().then((list) => {
      setMembers(list)
      setOfficers(buildOfficers(list))
    }).catch(() => {
      setOfficers(buildOfficers([]))
    })
  }, [])

  const isSameMember = (m) =>
    (m.id != null && member?.id != null && m.id === member.id) ||
    (m.employeeId && member?.employeeId && m.employeeId.toLowerCase() === member.employeeId.toLowerCase())

  const loggedIn = officers.some((o) => o.member && isSameMember(o.member)) || !member?.id
    ? null
    : member

  function openEdit(role) {
    const current = officers.find((o) => o.key === role.key)?.member
    setShowEdit(true)
    setEditing({ key: role.key, label: role.label, value: current?.id ? String(current.id) : '', originalId: current?.id ? String(current.id) : null })
  }

  async function sendBirthdayEmailsNow() {
    setSendingBirthdayEmails(true)
    setBirthdayEmailStatus('')
    try {
      const result = await api.sendBirthdayEmailsNow()
      setBirthdayEmailStatus(result.failed > 0
        ? t('birthday_emails_failed', { count: result.failed })
        : t('birthday_emails_sent', { count: result.sent }))
    } catch (err) {
      setBirthdayEmailStatus(err.message || t('request_failed'))
    } finally {
      setSendingBirthdayEmails(false)
    }
  }

  async function saveEdit() {
    const targetId = editing.value || editing.originalId
    if (!targetId) { setShowEdit(false); return }
    try {
      const roleToSend = editing.value ? editing.key : 'NONE'
      await api.updateMemberCommitteeRole(targetId, roleToSend)
      setShowEdit(false)
      setEditing({})
      const list = await api.getMembers()
      setMembers(list)
      setOfficers(buildOfficers(list))
    } catch (err) {
      alert(err.message || t('request_failed'))
    }
  }

  return (
    <div className="app-shell dash-page">
      <section className="dash-welcome">
        <div className="dash-welcome-copy">
          <span className="dash-kicker"><span />{t('dashboard')}</span>
          <h1>{t('welcome_back')}<br /><strong>{member?.fullName || ''}</strong></h1>
          <p>{t('dashboard_intro')}</p>
        </div>
        <div className="dash-welcome-meta">
          <span className="dash-date">{today}</span>
          <span className="dash-member-meta">
            {[member?.employeeId, member?.department].filter(Boolean).join(' · ')}
          </span>
        </div>
      </section>

      <div className="dash-grid">
        <div className="dash-main">
          <section className="panel">
            <header className="panel-head">
              <Megaphone size={17} color="var(--color-primary)" />
              <h3>{t('announcements')}</h3>
              <span className="panel-extra">
                {isAdmin && wishes.birthdays.length > 0 && (
                  <button className="link-btn" onClick={sendBirthdayEmailsNow} disabled={sendingBirthdayEmails}>
                    <Mail size={13} /> {sendingBirthdayEmails ? '...' : t('send_birthday_emails')}
                  </button>
                )}
                <button className="link-btn" onClick={() => navigate('/announcements')}>{t('view_all')}</button>
              </span>
            </header>
            <div className="panel-body">
              {birthdayEmailStatus && <p className="muted" role="status">{birthdayEmailStatus}</p>}
              {announcements.length === 0 && !hasCelebrations && <p className="empty">{t('no_announcements')}</p>}
              {wishes.birthdays.map((m) => (
                <div key={`bday-${m.id}`} className="panel-item" style={{ borderLeft: '3px solid var(--color-primary)', paddingLeft: 8 }}>
                  <strong style={{ display: 'block', fontSize: 13.5 }}>🎂 {t('birthday_wish', { role: roleLabel(m), name: m.full_name })}</strong>
                  <p className="muted" style={{ margin: '3px 0 0' }}>{t('today_celebrations')}</p>
                </div>
              ))}
              {wishes.anniversaries.map((m) => (
                <div key={`ann-${m.id}`} className="panel-item" style={{ borderLeft: '3px solid var(--color-primary)', paddingLeft: 8 }}>
                  <strong style={{ display: 'block', fontSize: 13.5 }}>💍 {t('anniversary_wish', { role: roleLabel(m), name: m.full_name })}</strong>
                  <p className="muted" style={{ margin: '3px 0 0' }}>{t('today_celebrations')}</p>
                </div>
              ))}
              {announcements.map((a) => (
                <div key={a.id} className="panel-item">
                  <strong style={{ display: 'block', fontSize: 13.5 }}>{a.title}</strong>
                  <p className="muted" style={{ margin: '3px 0 0' }}>{a.body?.slice(0, 110)}</p>
                </div>
              ))}
            </div>
          </section>
        </div>

        <aside className="dash-side">
          <section className="stat-banner" aria-label={t('dashboard_overview')}>
            <div className="stat-grid">
              <div className="stat stat-complaints"><span className="stat-icon"><FileWarning size={18} /></span><b>{summary.pendingComplaints}</b><span>{t('stat_complaints')}</span></div>
              <div className="stat stat-meetings"><span className="stat-icon"><CalendarDays size={18} /></span><b>{summary.upcomingMeetings}</b><span>{t('stat_meetings')}</span></div>
              <div className="stat stat-members"><span className="stat-icon"><Users size={18} /></span><b>{summary.totalMembers}</b><span>{t('stat_new_members')}</span></div>
            </div>
          </section>

          <section className="panel">
            <header className="panel-head">
              <LayoutGrid size={17} color="var(--color-primary)" />
              <h3>{t('committee_structure')}</h3>
              {isAdmin && (
                <span className="panel-extra">
                  <button className="link-btn" onClick={() => setShowEdit(true)}>
                    <Pencil size={13} /> {t('edit')}
                  </button>
                </span>
              )}
            </header>
            <div className="hierarchy">
              {officers.map((o) => (
                <div key={o.key}>
                  <div className="hier-row">
                    <AvatarBadge src={o.member?.profilePhotoUrl} name={o.member?.fullName || o.label} alt={o.label} />
                    <div className="hier-info">
                      <b>{o.member?.fullName || o.label}</b>
                      <small>{o.member?.designation || o.member?.department || o.label}</small>
                    </div>
                    <span className={`role-badge ${ROLE_BADGE[o.key] || ''}`}>{o.label}</span>
                  </div>
                  <div className="hier-arrow"><ArrowDown size={15} /></div>
                </div>
              ))}
              {loggedIn && (
                <div>
                  <div className="hier-row">
                    <AvatarBadge src={loggedIn.profilePhotoUrl} name={loggedIn.fullName} alt={loggedIn.fullName} />
                    <div className="hier-info">
                      <b>{loggedIn.fullName}</b>
                      <small>{loggedIn.designation || loggedIn.department || ''}</small>
                    </div>
                    <span
                      className={`role-badge ${(loggedIn.committeeRole || loggedIn.committee_role)
                        ? ROLE_BADGE[loggedIn.committeeRole || loggedIn.committee_role] || ''
                        : loggedIn.role === 'ADMIN' ? 'role-admin' : 'role-member'}`}
                    >
                      {roleLabel(loggedIn)}
                    </span>
                  </div>
                  <div className="hier-arrow"><ArrowDown size={15} /></div>
                </div>
              )}
              <div className="hier-row members-row">
                <div className="hier-photo"><Users size={17} /></div>
                <div className="hier-info">
                  <b>{t('all_members')}</b>
                  <small>{summary.totalMembers} {t('members')}</small>
                </div>
              </div>
            </div>
          </section>

        </aside>
      </div>

      <section className="panel">
        <header className="panel-head">
          <LayoutGrid size={17} color="var(--color-primary)" />
          <h3>{t('quick_menu')}</h3>
        </header>
        <div className="quick-row">
          {QUICK.map(({ key, icon: Icon, to }) => (
            <button key={key} className="quick-item" onClick={() => navigate(to)}>
              <span className="quick-icon"><Icon size={18} /></span>
              <span>{t(key)}</span>
            </button>
          ))}
        </div>
      </section>

      {showEdit && (
        <div className="modal-overlay" onClick={() => setShowEdit(false)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 style={{ margin: 0 }}>{t('committee_structure')}</h3>
              <button className="modal-close" onClick={() => setShowEdit(false)}><X size={18} /></button>
            </div>
            {!editing.key ? (
              officers.map((o) => (
                <div key={o.key} className="hier-row" style={{ marginBottom: 8, cursor: 'pointer' }}
                     onClick={() => openEdit(o)}>
                  <AvatarBadge src={o.member?.profilePhotoUrl} name={o.member?.fullName || o.label} />
                  <div className="hier-info">
                    <b>{o.member?.fullName || t('no_member')}</b>
                    <small>{o.label}</small>
                  </div>
                  <Pencil size={15} color="var(--color-text-muted)" />
                </div>
              ))
            ) : (
              <div>
                <p style={{ fontSize: 13, color: 'var(--color-text-muted)', margin: '0 0 8px' }}>
                  {t('assign_role')}: <b style={{ color: 'var(--color-text)' }}>{editing.label}</b>
                </p>
                <select className="input" value={editing.value || ''}
                        onChange={(e) => setEditing({ ...editing, value: e.target.value })}>
                  <option value="">{t('no_member')}</option>
                  {members.map((m) => (
                    <option key={m.id} value={m.id}>{m.fullName} ({m.employeeId}){m.committeeRole ? ` - ${t(m.committeeRole.toLowerCase())}` : ''}</option>
                  ))}
                </select>
                <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
                  <button className="btn btn-accent btn-block" onClick={saveEdit}>{t('save')}</button>
                  <button className="btn btn-outline btn-block" onClick={() => setEditing({})}>{t('cancel')}</button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  )
}