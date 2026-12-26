import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { ArrowRight, Building2, Eye, EyeOff, LockKeyhole, Mail, UserRound } from 'lucide-react'
import { api } from '../services/api'
import { supabase } from '../services/supabase'
import logo from '../assets/logo.jpg'

const DEPARTMENTS = ['Maintenance', 'PMT', 'Production & Assembly', 'Quality', 'Tool & Die']

export default function Login() {
  const { t } = useTranslation()
  const [mode, setMode] = useState('employee') // 'employee' | 'otp' | 'register'
  const [employeeId, setEmployeeId] = useState('')
  const [password, setPassword] = useState('')
  const [phone, setPhone] = useState('')
  const [otp, setOtp] = useState('')
  const [otpSent, setOtpSent] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(false)
  const [showReset, setShowReset] = useState(false)
  const [resetField, setResetField] = useState('')
  const [resetMsg, setResetMsg] = useState('')
  const [resetLink, setResetLink] = useState('')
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
      const result = await api.loginEmployeeId(employeeId, password)
      await supabase.auth.setSession({
        access_token: result.token,
        refresh_token: result.token,
      })
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleRegister(e) {
    e.preventDefault()
    setError(''); setSuccess(''); setLoading(true)
    try {
      await api.addMember({
        employeeId,
        fullName: regFullName,
        email: regEmail.trim() || null,
        department: regDepartment,
        phoneNumber: regPhone,
        password,
        dateOfBirth: regDob || null,
      })
      setSuccess('Account created! You can now log in.')
      setMode('employee')
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleSendOtp(e) {
    e.preventDefault()
    setError(''); setLoading(true)
    try {
      await api.requestOtp(phone)
      setOtpSent(true)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleVerifyOtp(e) {
    e.preventDefault()
    setError(''); setLoading(true)
    try {
      const result = await api.verifyOtp(phone, otp)
      await supabase.auth.setSession({
        access_token: result.access_token,
        refresh_token: result.refresh_token,
      })
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleResetPassword(e) {
    e.preventDefault()
    setResetMsg(''); setResetLink(''); setResetting(true)
    try {
      const isEmail = resetField.includes('@')
      const result = await api.requestPasswordReset(
        isEmail ? { email: resetField } : { employee_id: resetField }
      )
      setResetMsg(t('reset_link_sent'))
      setResetLink(result.recovery_link)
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
            <h2>{mode === 'register' ? 'Create account' : mode === 'otp' ? 'Login with OTP' : 'Sign in'}</h2>
          </div>

          <div className="login-tabs" role="tablist">
            <button className={mode === 'employee' ? 'active' : ''} onClick={() => { setMode('employee'); setError(''); setSuccess('') }}>
              Employee
            </button>
            <button className={mode === 'otp' ? 'active' : ''} onClick={() => { setMode('otp'); setOtpSent(false); setError(''); setSuccess('') }}>
              OTP
            </button>
            <button className={mode === 'register' ? 'active' : ''} onClick={() => { setMode('register'); setError(''); setSuccess('') }}>
              Register
            </button>
          </div>

          {error && <p className="login-message login-error">{error}</p>}
          {success && <p className="login-message login-success">{success}</p>}

          {mode === 'employee' && (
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

              <button type="button" className="forgot-link" onClick={() => setShowReset(!showReset)}>{t('forgot_password')}</button>
              <button className="login-submit" disabled={loading}>
                <span>{loading ? 'Signing in...' : 'Sign in'}</span><ArrowRight />
              </button>

              {showReset && (
                <form className="reset-form" onSubmit={handleResetPassword}>
                  <label>Reset password</label>
                  <input className="login-reset-input" placeholder={t('reset_email_or_id')} value={resetField} onChange={(e) => setResetField(e.target.value)} required />
                  <button className="login-submit compact" disabled={resetting}><span>{resetting ? 'Sending...' : t('send_reset_link')}</span></button>
                  {resetMsg && <p className="login-message login-error">{resetMsg}</p>}
                  {resetLink && <a className="reset-link" href={resetLink}>{t('open_reset_link')}</a>}
                </form>
              )}
            </form>
          )}

          {mode === 'register' && (
            <form className="login-form register-form" onSubmit={handleRegister}>
              <label>Employee ID</label>
              <div className="login-field"><UserRound /><input placeholder="Employee ID" value={employeeId} onChange={(e) => setEmployeeId(e.target.value)} required /></div>
              <label>Full name</label>
              <div className="login-field"><UserRound /><input placeholder="Full name" value={regFullName} onChange={(e) => setRegFullName(e.target.value)} required /></div>
              <label>{t('email')}</label>
              <div className="login-field"><Mail /><input type="email" autoComplete="email" placeholder={t('email')} value={regEmail} onChange={(e) => setRegEmail(e.target.value)} /></div>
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

          {mode === 'otp' && (
            <form className="login-form" onSubmit={otpSent ? handleVerifyOtp : handleSendOtp}>
              {!otpSent ? (
                <>
                  <label>Phone number</label>
                  <div className="login-field"><UserRound /><input placeholder="+91XXXXXXXXXX" value={phone} onChange={(e) => setPhone(e.target.value)} required /></div>
                  <button className="login-submit" disabled={loading}><span>{loading ? 'Sending...' : 'Send OTP'}</span><ArrowRight /></button>
                </>
              ) : (
                <>
                  <label>One-time password</label>
                  <div className="login-field"><LockKeyhole /><input placeholder="6-digit OTP" value={otp} onChange={(e) => setOtp(e.target.value)} required maxLength={6} /></div>
                  <button className="login-submit" disabled={loading}><span>{loading ? 'Verifying...' : 'Verify & login'}</span><ArrowRight /></button>
                  <button type="button" className="forgot-link" onClick={() => setOtpSent(false)}>Change phone number</button>
                </>
              )}
            </form>
          )}

          <p className="login-security"><LockKeyhole /> Secure member access</p>
        </div>
      </section>
    </main>
  )
}
