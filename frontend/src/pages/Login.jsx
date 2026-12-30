import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { ArrowRight, Building2, Eye, EyeOff, LockKeyhole, Mail, UserRound } from 'lucide-react'
import { api } from '../services/api'
import { supabase } from '../services/supabase'
import logo from '../assets/logo.jpg'

const DEPARTMENTS = ['Maintenance', 'PMT', 'Production & Assembly', 'Quality', 'Tool & Die']

function friendlyAuthError(err) {
  if (err?.serverWaking) {
    return 'Server is waking up (free hosting sleeps when idle). Please try again in a few seconds.'
  }
  return err?.message || 'Request failed'
}

export default function Login() {
  const { t } = useTranslation()
  useEffect(() => {
    api.warmUp()
  }, [])
  const [mode, setMode] = useState('employee') // 'employee' | 'register'
  const [employeeId, setEmployeeId] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(false)
  const [showReset, setShowReset] = useState(false)
  const [resetEmail, setResetEmail] = useState('')
  const [resetCode, setResetCode] = useState('')
  const [resetPassword, setResetPassword] = useState('')
  const [confirmResetPassword, setConfirmResetPassword] = useState('')
  const [resetCodeSent, setResetCodeSent] = useState(false)
  const [resetComplete, setResetComplete] = useState(false)
  const [resetMsg, setResetMsg] = useState('')
  const [resetting, setResetting] = useState(false)

  const [regFullName, setRegFullName] = useState('')
  const [regEmail, setRegEmail] = useState('')
  const [regDepartment, setRegDepartment] = useState('')
  const [regPhone, setRegPhone] = useState('')
  const [regDob, setRegDob] = useState('')

  const [showPassword, setShowPassword] = useState(false)

  async function handleEmployeeLogin(e) {
    e.preventDefault()
    setError(''); setLoading(true)
    try {
      const result = await api.loginEmployeeId(employeeId.trim(), password)
      await supabase.auth.setSession({
        access_token: result.token,
        refresh_token: result.token,
      })
    } catch (err) {
      setError(friendlyAuthError(err))
    } finally {
      setLoading(false)
    }
  }

  async function handleRegister(e) {
    e.preventDefault()
    setError(''); setSuccess(''); setLoading(true)
    try {
      await api.selfRegister({
        employeeId: employeeId.trim(),
        fullName: regFullName.trim(),
        email: regEmail.trim(),
        department: regDepartment,
        phoneNumber: regPhone.trim(),
        password,
        dateOfBirth: regDob || null,
      })
      setSuccess('Account created! A welcome email from Workers Committee has been sent to your email address. You can now log in.')
      setMode('employee')
      setEmployeeId('')
      setPassword('')
      setRegFullName('')
      setRegEmail('')
      setRegDepartment('')
      setRegPhone('')
      setRegDob('')
    } catch (err) {
      setError(friendlyAuthError(err))
    } finally {
      setLoading(false)
    }
  }

  async function handleSendResetCode(e) {
    e.preventDefault()
    setResetMsg(''); setResetting(true)
    try {
      await api.requestPasswordReset(resetEmail.trim())
      setResetCodeSent(true)
      setResetMsg(t('reset_code_sent'))
    } catch (err) {
      setResetMsg(err.message || 'Request failed')
    } finally {
      setResetting(false)
    }
  }

  async function handleConfirmReset(e) {
    e.preventDefault()
    if (resetPassword !== confirmResetPassword) {
      setResetMsg(t('password_mismatch'))
      return
    }
    setResetMsg(''); setResetting(true)
    try {
      await api.confirmPasswordReset({
        email: resetEmail.trim(),
        code: resetCode.trim(),
        newPassword: resetPassword,
      })
      setResetComplete(true)
      setResetMsg(t('password_updated'))
    } catch (err) {
      setResetMsg(err.message)
    } finally {
      setResetting(false)
    }
  }

  return (
    <main className="login-page">
      <section className="login-visual" aria-label="Workers Committee introduction">
        <div className="login-orbit login-orbit-one" />
        <div className="login-orbit login-orbit-two" />
        <header className="login-header">
          <div className="login-brand">
            <img src={logo} alt="" />
            <span>WORKERS<br /><strong>COMMITTEE</strong></span>
          </div>
          <span className="login-header-label">MEMBER PORTAL</span>
        </header>

        <div className="login-hero-copy">
          <p className="login-eyebrow"><span /> TOGETHER WE PROGRESS</p>
          <h1 aria-label="Building Better Future">
            <span>BUILDING</span>
            <span><em>BETTER</em></span>
            <span>FUTURE</span>
          </h1>
          <p className="login-hero-text">A united community supporting every worker with confidence, care and opportunity.</p>
        </div>

        <div className="login-visual-footer">
          <span>01</span>
          <div className="login-progress"><i /></div>
          <span>MEMBER SERVICES</span>
        </div>
      </section>

      <section className="login-panel">
        <div className="login-card">
          <div className="login-card-heading">
            <p>WELCOME BACK</p>
            <h2>{mode === 'register' ? 'Create account' : 'Sign in'}</h2>
          </div>

          <div className="login-tabs" role="tablist">
            <button className={mode === 'employee' ? 'active' : ''} onClick={() => { setMode('employee'); setError(''); setSuccess('') }}>
              Employee
            </button>
            <button className={mode === 'register' ? 'active' : ''} onClick={() => { setMode('register'); setError(''); setSuccess('') }}>
              Register
            </button>
          </div>

          {error && <p className="login-message login-error">{error}</p>}
          {success && <p className="login-message login-success">{success}</p>}

          {mode === 'employee' && (
            <>
            <form className="login-form" onSubmit={handleEmployeeLogin}>
              <label>Employee ID</label>
              <div className="login-field">
                <UserRound />
                <input placeholder="Enter your employee ID" value={employeeId} onChange={(e) => setEmployeeId(e.target.value)} required />
              </div>

              <label>Password</label>
              <div className="login-field">
                <LockKeyhole />
                <input type={showPassword ? 'text' : 'password'} placeholder="Enter your password" value={password} onChange={(e) => setPassword(e.target.value)} required />
                <button type="button" className="password-toggle" onClick={() => setShowPassword(!showPassword)} aria-label="Toggle password visibility">
                  {showPassword ? <EyeOff /> : <Eye />}
                </button>
              </div>

              <button type="button" className="forgot-link" onClick={() => {
                setShowReset(!showReset)
                setResetCodeSent(false)
                setResetComplete(false)
                setResetMsg('')
              }}>{t('forgot_password')}</button>
              <button className="login-submit" disabled={loading}>
                <span>{loading ? 'Signing in...' : 'Sign in'}</span><ArrowRight />
              </button>
            </form>

              {showReset && (
                <form className="reset-form" onSubmit={resetCodeSent ? handleConfirmReset : handleSendResetCode}>
                  <label>Reset password</label>
                  <input className="login-reset-input" type="email" autoComplete="email" placeholder={t('reset_email_or_id')} value={resetEmail} onChange={(e) => setResetEmail(e.target.value)} required disabled={resetCodeSent} />
                  {resetCodeSent && !resetComplete && <>
                    <input className="login-reset-input" inputMode="numeric" autoComplete="one-time-code" placeholder={t('reset_code')} value={resetCode} onChange={(e) => setResetCode(e.target.value)} maxLength={6} pattern="[0-9]{6}" required />
                    <input className="login-reset-input" type="password" autoComplete="new-password" placeholder={t('new_password')} value={resetPassword} onChange={(e) => setResetPassword(e.target.value)} minLength={8} required />
                    <input className="login-reset-input" type="password" autoComplete="new-password" placeholder={t('confirm_password')} value={confirmResetPassword} onChange={(e) => setConfirmResetPassword(e.target.value)} minLength={8} required />
                  </>}
                  {!resetComplete && <button className="login-submit compact" disabled={resetting}><span>{resetting ? 'Please wait...' : resetCodeSent ? t('update_password') : t('send_reset_code')}</span></button>}
                  {resetMsg && <p className={`login-message ${resetComplete || resetCodeSent ? 'login-success' : 'login-error'}`}>{resetMsg}</p>}
                </form>
              )}
                </>
          )}

          {mode === 'register' && (
            <form className="login-form register-form" onSubmit={handleRegister}>
              <label>Employee ID</label>
              <div className="login-field"><UserRound /><input placeholder="Employee ID" value={employeeId} onChange={(e) => setEmployeeId(e.target.value)} required /></div>
              <label>Full name</label>
              <div className="login-field"><UserRound /><input placeholder="Full name" value={regFullName} onChange={(e) => setRegFullName(e.target.value)} required /></div>
              <label>{t('email')}</label>
              <div className="login-field"><Mail /><input type="email" autoComplete="email" placeholder={t('email')} value={regEmail} onChange={(e) => setRegEmail(e.target.value)} required /></div>
              <label>Department</label>
              <div className="login-field"><Building2 /><select value={regDepartment} onChange={(e) => setRegDepartment(e.target.value)} required>
                <option value="" disabled>Select department</option>{DEPARTMENTS.map((department) => <option key={department} value={department}>{department}</option>)}
              </select></div>
              <label>Phone number</label>
              <div className="login-field"><UserRound /><input placeholder="Phone number" value={regPhone} onChange={(e) => setRegPhone(e.target.value)} required /></div>
              <label>Date of birth</label>
              <div className="login-field"><UserRound /><input type="date" value={regDob} onChange={(e) => setRegDob(e.target.value)} /></div>
              <label>Password</label>
              <div className="login-field"><LockKeyhole /><input type={showPassword ? 'text' : 'password'} placeholder="Create password" value={password} onChange={(e) => setPassword(e.target.value)} required /><button type="button" className="password-toggle" onClick={() => setShowPassword(!showPassword)}>{showPassword ? <EyeOff /> : <Eye />}</button></div>
              <button className="login-submit" disabled={loading}><span>{loading ? 'Creating...' : 'Create account'}</span><ArrowRight /></button>
            </form>
          )}

          <p className="login-security"><LockKeyhole /> Secure member access</p>
        </div>
      </section>
    </main>
  )
}
