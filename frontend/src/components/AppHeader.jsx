import { useEffect, useRef, useState } from 'react'
import { NavLink, useLocation, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import {
  Bell, ChevronDown, LogOut, Maximize, Minimize, Settings as SettingsIcon, Wallet,
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'
import logo from '../assets/logo.jpg'
function AvatarCircle({ src, name }) {
  const initial = (name || '').trim().charAt(0).toUpperCase() || '?'
  return (
    <span className="avatar-circle">
      <span>{initial}</span>
      {src && (
        <img
          src={src}
          alt=""
          onError={(e) => { e.currentTarget.style.display = 'none' }}
        />
      )}
    </span>
  )
}

const NAV = [
  { to: '/', key: 'home', icon: null },
  { to: '/announcements', key: 'announcements', icon: null },
  { to: '/members', key: 'members', icon: null },
  { to: '/complaints', key: 'complaints', icon: null },
  { to: '/meetings', key: 'meetings', icon: null },
  { to: '/documents', key: 'documents', icon: null },
  { to: '/labour-laws', key: 'labour_laws', icon: null },
  { to: '/loan-application', key: 'loan_application', icon: Wallet },
  { to: '/leave', key: 'leave', icon: null },
  { to: '/polls', key: 'polls', icon: null },
  { to: '/calculators', key: 'calculators', icon: null },
]

const TITLES = {
  '/': 'dashboard',
  '/announcements': 'announcements',
  '/members': 'members',
  '/complaints': 'complaints',
  '/meetings': 'meetings',
  '/documents': 'documents',
  '/labour-laws': 'labour_laws',
  '/loan-application': 'loan_application',
  '/leave': 'leave',
  '/polls': 'polls',
  '/calculators': 'calculators',
  '/settings': 'settings',
}

export default function AppHeader() {
  const { t } = useTranslation()
  const { member, signOut } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const menuRef = useRef(null)
  const notifRef = useRef(null)
  const [menuOpen, setMenuOpen] = useState(false)
  const [isFull, setIsFull] = useState(false)
  const [loanNotifs, setLoanNotifs] = useState([])
  const [notifOpen, setNotifOpen] = useState(false)
  const [notifCount, setNotifCount] = useState(0)

  const pageKey = TITLES[location.pathname] || 'dashboard'

  useEffect(() => {
    api.unreadLoanNotificationCount().then((d) => setNotifCount(d.count || 0)).catch(() => {})
  }, [location.pathname, notifOpen])

  useEffect(() => {
    function onClick(e) {
      if (menuRef.current && !menuRef.current.contains(e.target)) setMenuOpen(false)
      if (notifRef.current && !notifRef.current.contains(e.target)) setNotifOpen(false)
    }
    document.addEventListener('mousedown', onClick)
    return () => document.removeEventListener('mousedown', onClick)
  }, [])

  function toggleNotifications() {
    setNotifOpen((o) => {
      if (!o) api.myLoanNotifications().then(setLoanNotifs).catch(() => {})
      return !o
    })
  }

  async function openLoanApplication() {
    setNotifOpen(false)
    for (const n of loanNotifs.filter((x) => !x.isRead)) {
      await api.markLoanNotificationRead(n.id).catch(() => {})
    }
    setNotifCount(0)
    navigate('/loan-application')
  }

  function toggleFullscreen() {
    if (document.fullscreenElement) {
      document.exitFullscreen()
      setIsFull(false)
    } else {
      document.documentElement.requestFullscreen().then(() => setIsFull(true)).catch(() => {})
    }
  }

  return (
    <header className="app-header">
      <div className="top-nav">
        <div className="brand" onClick={() => navigate('/')}>
          <img
            src={logo}
            alt="Workers Committee"
            className="brand-logo"
            onError={(e) => { e.currentTarget.style.display = 'none' }}
          />
          <span className="brand-name">{t('app_name')}</span>
        </div>

        <nav className="main-nav">
          {NAV.map(({ to, key, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) => (isActive ? 'active' : '')}
              end={to === '/'}
            >
              {Icon && <Icon size={14} style={{ verticalAlign: '-2px', marginRight: 4 }} />}
              {t(key)}
            </NavLink>
          ))}
        </nav>

        <div className="top-actions" ref={menuRef}>
          <button className="avatar-btn" onClick={() => setMenuOpen((o) => !o)}>
            <AvatarCircle src={member?.profilePhotoUrl} name={member?.fullName || member?.employeeId} />
            <ChevronDown size={15} />
          </button>
          {menuOpen && (
            <div className="profile-menu">
              <div className="pm-user">
                <AvatarCircle src={member?.profilePhotoUrl} name={member?.fullName || member?.employeeId} />
                <div style={{ minWidth: 0 }}>
                  <b>{member?.fullName || ''}</b>
                  <small>{member?.committeeRole || member?.role || ''}</small>
                </div>
              </div>
              <button className="pm-item" onClick={() => { setMenuOpen(false); navigate('/settings') }}>
                <SettingsIcon size={15} /> {t('settings')}
              </button>
              <button className="pm-item danger" onClick={signOut}>
                <LogOut size={15} /> {t('logout')}
              </button>
            </div>
          )}
        </div>
      </div>

      <div className="sub-header">
        <div className="sub-inner">
          <h2 className="page-title">{t(pageKey)}</h2>
          <div className="sub-actions">
            <button className="icon-btn" title={t('notifications')} onClick={toggleNotifications}
                    style={{ position: 'relative' }}>
              <Bell size={17} />
              {notifCount > 0 && <span className="notif-dot">{notifCount}</span>}
            </button>
            {notifOpen && (
              <div className="notif-menu" ref={notifRef}>
                <div className="pm-user">
                  <b style={{ fontSize: 13 }}>{t('notifications')}</b>
                  {notifCount > 0 && (
                    <button className="link-btn" onClick={openLoanApplication}>{t('mark_all_read')}</button>
                  )}
                </div>
                {loanNotifs.length === 0 && <p className="empty" style={{ padding: 12 }}>{t('no_notifications')}</p>}
                {loanNotifs.map((n) => (
                  <button key={n.id} className="pm-item" onClick={openLoanApplication} style={{ whiteSpace: 'normal', alignItems: 'flex-start' }}>
                    <span className={`notif-dot-static ${n.isRead ? 'read' : ''}`} />
                    <span style={{ flex: 1, fontSize: 12 }}>
                      {n.message}
                      <small style={{ display: 'block', color: 'var(--color-text-muted)', marginTop: 2 }}>
                        {new Date(n.createdAt).toLocaleString()}
                      </small>
                    </span>
                  </button>
                ))}
              </div>
            )}
            <button className="icon-btn" onClick={toggleFullscreen} title={t('fullscreen')}>
              {isFull ? <Minimize size={17} /> : <Maximize size={17} />}
            </button>
          </div>
        </div>
      </div>
    </header>
  )
}