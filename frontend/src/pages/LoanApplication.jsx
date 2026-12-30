import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { FileText, Trash2 } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../services/api'
import BulkDeleteBar, { useBulkDelete } from '../components/BulkDeleteBar'

const APPROVAL_ROLES = [
  { key: 'treasurer', labelKey: 'treasurer' },
  { key: 'secretary', labelKey: 'general_secretary' },
  { key: 'president', labelKey: 'president' },
]

const ONES = ['', 'One', 'Two', 'Three', 'Four', 'Five', 'Six', 'Seven', 'Eight', 'Nine', 'Ten',
  'Eleven', 'Twelve', 'Thirteen', 'Fourteen', 'Fifteen', 'Sixteen', 'Seventeen', 'Eighteen', 'Nineteen']
const TENS = ['', '', 'Twenty', 'Thirty', 'Forty', 'Fifty', 'Sixty', 'Seventy', 'Eighty', 'Ninety']

function twoDigit(n) {
  if (n < 20) return ONES[n]
  return TENS[Math.floor(n / 10)] + (n % 10 > 0 ? ' ' + ONES[n % 10] : '')
}

function amountInWords(amount) {
  const val = Number(amount || 0)
  if (!val) return ''
  const rupees = Math.floor(val)
  const paise = Math.round((val - rupees) * 100)
  let words = (rupees === 0 ? 'Zero' : (() => {
    let n = rupees, sb = ''
    const crore = Math.floor(n / 10000000)
    n = n % 10000000
    const lakh = Math.floor(n / 100000)
    n = n % 100000
    const thousand = Math.floor(n / 1000)
    n = n % 1000
    const hundred = Math.floor(n / 100)
    const rest = n % 100
    if (crore) sb += twoDigit(crore) + ' Crore '
    if (lakh) sb += twoDigit(lakh) + ' Lakh '
    if (thousand) sb += twoDigit(thousand) + ' Thousand '
    if (hundred) sb += ONES[hundred] + ' Hundred '
    if (rest) sb += twoDigit(rest)
    return sb.trim()
  })())
  if (paise > 0) words += ' and ' + twoDigit(paise) + ' Paise'
  return words + ' Only'
}

function today() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

export default function LoanApplication() {
  const { t } = useTranslation()
  const { member } = useAuth()
  const [memberFresh, setMemberFresh] = useState(member)
  const effectiveRole = memberFresh?.committeeRole || ''
  const isCommittee = ['PRESIDENT', 'SECRETARY', 'TREASURER'].includes(effectiveRole)
  const isAdmin = ['ADMIN', 'SUPER_ADMIN'].includes(memberFresh?.role)
  const [tab, setTab] = useState('new')
  const [mine, setMine] = useState([])
  const [approvals, setApprovals] = useState([])
  const [records, setRecords] = useState([])
  const [msg, setMsg] = useState('')
  const [isError, setIsError] = useState(false)
  const [form, setForm] = useState({
    applicationDate: today(),
    loanCreditDate: '',
    loanClosingDate: '',
    mobileNo: member?.phoneNumber || '',
    reason: '',
    amount: '',
    amountInWords: '',
    acknowledgedSignature: false,
  })

  const bulk = useBulkDelete(isAdmin && tab === 'records' ? records : [])

  useEffect(() => { setMemberFresh(member) }, [member])

  useEffect(() => {
    setMemberFresh(member)
    const committee0 = ['PRESIDENT', 'SECRETARY', 'TREASURER'].includes(member?.committeeRole)
    const admin0 = ['ADMIN', 'SUPER_ADMIN'].includes(member?.role)
    api.myLoanApplications().then(setMine).catch(() => {})
    if (committee0) api.loanApprovals().then(setApprovals).catch(() => {})
    if (committee0 || admin0) api.loanRecords().then(setRecords).catch(() => {})
    api.getMyProfile()
      .then((p) => {
        setMemberFresh(p)
        const committee = ['PRESIDENT', 'SECRETARY', 'TREASURER'].includes(p?.committeeRole)
        const admin = ['ADMIN', 'SUPER_ADMIN'].includes(p?.role)
        if (committee && !committee0) api.loanApprovals().then(setApprovals).catch(() => {})
        if ((committee || admin) && !(committee0 || admin0)) api.loanRecords().then(setRecords).catch(() => {})
      })
      .catch(() => {})
  }, [])

  async function loadAll() {
    api.myLoanApplications().then(setMine).catch(() => {})
    if (isCommittee) api.loanApprovals().then(setApprovals).catch(() => {})
    if (isCommittee || isAdmin) api.loanRecords().then(setRecords).catch(() => {})
  }

  function onAmountChange(v) {
    const amount = v.replace(/[^0-9.]/g, '')
    setForm({ ...form, amount, amountInWords: amount ? amountInWords(amount) : '' })
  }

  async function submit(e) {
    e.preventDefault()
    setMsg('')
    if (!form.acknowledgedSignature) {
      setMsg(t('sign_ack_message')); setIsError(true)
      return
    }
    if (Number(form.amount) > 50000) {
      setMsg('Amount requested cannot exceed ₹50,000'); setIsError(true)
      return
    }
    try {
      await api.submitLoanApplication({
        applicationDate: form.applicationDate,
        loanCreditDate: form.loanCreditDate || null,
        loanClosingDate: form.loanClosingDate || null,
        mobileNo: form.mobileNo,
        reason: form.reason,
        amount: Number(form.amount),
        amountInWords: form.amountInWords,
        acknowledgedSignature: form.acknowledgedSignature,
      })
      setForm({
        applicationDate: today(), loanCreditDate: '', loanClosingDate: '',
        mobileNo: member?.phoneNumber || '', reason: '', amount: '',
        amountInWords: '', acknowledgedSignature: false,
      })
      setMsg(t('loan_submitted')); setIsError(false)
      setTab('mine')
      loadAll()
    } catch (err) {
      setMsg(err.message); setIsError(true)
    }
  }

  async function review(loan, decision) {
    const remarks = decision === 'REJECTED' ? window.prompt(t('remarks') + ':') || '' : ''
    try {
      await api.reviewLoanApplication(loan.id, { decision, remarks })
      loadAll()
    } catch (err) {
      setMsg(err.message); setIsError(true)
    }
  }

  async function removeLoan(l) {
    if (!window.confirm(`Delete loan record ${l.applicationNo} for ${l.empName || l.empNo}?`)) return
    setMsg(''); setIsError(false)
    try {
      await api.deleteLoan(l.id)
      bulk.drop(l.id)
      await Promise.all([loadAll(), api.myLoanApplications().then(setMine).catch(() => {})])
    } catch (err) {
      setMsg(err.message); setIsError(true)
    }
  }

  async function removeSelectedLoans() {
    setMsg(''); setIsError(false)
    const res = await bulk.removeSelected({
      itemNoun: 'loan records',
      deleteFn: (id) => api.deleteLoan(id),
      reload: () => Promise.all([loadAll(), api.myLoanApplications().then(setMine).catch(() => {})]),
    })
    if (res) {
      if (res.failed > 0) {
        setMsg(`Deleted ${res.deleted} of ${res.total} loan records. ${res.failed} could not be deleted.`); setIsError(true)
      } else {
        setMsg(`Deleted ${res.deleted} loan record(s)`); setIsError(false)
      }
    }
  }

  const statusBadge = (s) => {
    const cls = { PENDING: 'badge-open', APPROVED: 'badge-resolved', REJECTED: 'badge-rejected' }[s] || 'badge-open'
    const label = { PENDING: t('pending'), APPROVED: t('approved'), REJECTED: t('rejected') }[s] || s
    return <span className={`badge ${cls}`}>{label}</span>
  }

  return (
    <div className="app-shell">

      <div className="card" style={{ textAlign: 'center', background: 'linear-gradient(135deg, var(--color-primary), var(--color-primary-light))', border: 'none' }}>
        <div style={{ color: 'var(--color-accent)', fontWeight: 800, fontSize: 13, letterSpacing: '0.04em' }}>
          {t('loan_header_company')}
        </div>
        <div style={{ color: '#fff', fontWeight: 700, fontSize: 15, marginTop: 4 }}>
          {t('loan_header_committee')}
        </div>
        <div style={{ color: 'rgba(255,255,255,0.8)', fontWeight: 600, fontSize: 12, marginTop: 2 }}>
          {t('loan_form_title')}
        </div>
      </div>

      {msg && <p style={{ color: isError ? 'var(--color-danger)' : 'var(--color-primary)', fontSize: 13, padding: '0 16px', textAlign: 'center' }}>{msg}</p>}

      <div style={{ display: 'flex', gap: 8, padding: '12px 16px 0', flexWrap: 'wrap' }}>
        <button className={`btn ${tab === 'new' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setTab('new')}>New</button>
        <button className={`btn ${tab === 'mine' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setTab('mine')}>{t('my_loan_applications')}</button>
        {isCommittee && <button className={`btn ${tab === 'approvals' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setTab('approvals')}>{t('my_approvals')} ({approvals.length})</button>}
        {(isCommittee || isAdmin) && <button className={`btn ${tab === 'records' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setTab('records')}>{t('loan_records')}</button>}
      </div>

      {tab === 'new' && (
        <form className="card" onSubmit={submit} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {/* Top fields - 2 column layout */}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <div>
              <label style={labelStyle}>{t('application_no')}</label>
              <input className="input" value="(Auto-generated)" readOnly disabled style={{ background: 'var(--color-bg)' }} />
            </div>
            <div>
              <label style={labelStyle}>{t('loan_date')}</label>
              <input className="input" type="date" required value={form.applicationDate}
                     onChange={(e) => setForm({ ...form, applicationDate: e.target.value })} />
            </div>
            <div>
              <label style={labelStyle}>{t('loan_credit_date')}</label>
              <input className="input" type="date" value={form.loanCreditDate}
                     onChange={(e) => setForm({ ...form, loanCreditDate: e.target.value })} />
            </div>
            <div>
              <label style={labelStyle}>{t('loan_closing_date')}</label>
              <input className="input" type="date" value={form.loanClosingDate}
                     onChange={(e) => setForm({ ...form, loanClosingDate: e.target.value })} />
            </div>
            <div>
              <label style={labelStyle}>{t('emp_no')}</label>
              <input className="input" value={member?.employeeId || ''} readOnly disabled style={{ background: 'var(--color-bg)' }} />
            </div>
            <div>
              <label style={labelStyle}>{t('dept')}</label>
              <input className="input" value={member?.department || ''} readOnly disabled style={{ background: 'var(--color-bg)' }} />
            </div>
            <div>
              <label style={labelStyle}>{t('emp_name')}</label>
              <input className="input" value={member?.fullName || ''} readOnly disabled style={{ background: 'var(--color-bg)' }} />
            </div>
            <div>
              <label style={labelStyle}>{t('mobile_no')}</label>
              <input className="input" value={form.mobileNo} onChange={(e) => setForm({ ...form, mobileNo: e.target.value })} />
            </div>
          </div>

          {/* Static info block */}
          <div style={{ background: 'var(--color-bg)', border: '1px solid var(--color-border)', borderRadius: 10, padding: 12 }}>
            <div style={{ fontSize: 12, fontWeight: 800, color: 'var(--color-primary)', marginBottom: 6 }}>
              <FileText size={13} style={{ verticalAlign: '-2px', marginRight: 4 }} />{t('loan_eligibility')}
            </div>
            <p style={{ fontSize: 12, color: 'var(--color-text)', margin: '0 0 10px' }}>{t('loan_eligibility_text')}</p>
            <div style={{ fontSize: 12, fontWeight: 800, color: 'var(--color-primary)', marginBottom: 6 }}>
              <FileText size={13} style={{ verticalAlign: '-2px', marginRight: 4 }} />{t('deductions_conditions')}
            </div>
            <p style={{ fontSize: 12, color: 'var(--color-text)', margin: 0 }}>{t('deductions_conditions_text')}</p>
          </div>

          {/* Form inputs */}
          <div style={{ fontSize: 13, fontWeight: 800, color: 'var(--color-primary)', marginTop: 4 }}>
            {t('loan_reasons_title')}
          </div>
          <textarea className="input" rows={4} required placeholder={t('loan_reason')}
                    value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <div>
              <label style={labelStyle}>{t('loan_amount_requested')}</label>
              <input className="input" type="text" inputMode="decimal" required placeholder="₹ 0.00"
                     value={form.amount} onChange={(e) => onAmountChange(e.target.value)} />
            </div>
            <div>
              <label style={labelStyle}>{t('amount_in_words')}</label>
              <input className="input" value={form.amountInWords} readOnly disabled style={{ background: 'var(--color-bg)' }} />
            </div>
          </div>

          {/* Declaration */}
          <div style={{ fontSize: 12.5, lineHeight: 1.5, color: 'var(--color-text)', background: 'var(--color-bg)', border: '1px solid var(--color-border)', borderRadius: 10, padding: 12 }}>
            {t('loan_declaration')}
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 10, fontSize: 12.5, fontWeight: 600 }}>
              <input type="checkbox" checked={form.acknowledgedSignature}
                     onChange={(e) => setForm({ ...form, acknowledgedSignature: e.target.checked })} />
              <span>{t('signature_of_employee')} — {t('sign_ack_message')}</span>
            </label>
          </div>

          <button className="btn btn-accent btn-block">{t('submit_application')}</button>
        </form>
      )}

      {tab === 'mine' && mine.length === 0 && <p style={{ padding: '12px 16px', fontSize: 13, color: 'var(--color-text-muted)' }}>{t('no_loan_applications')}</p>}
      {tab === 'mine' && mine.map((l) => (
        <div key={l.id} className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 6 }}>
            <strong style={{ fontSize: 13 }}>{t('loan_no')}: {l.applicationNo}</strong>
            {statusBadge(l.status)}
          </div>
          <p style={{ fontSize: 13, margin: '6px 0 0' }}>{t('loan_amount')}: ₹{Number(l.amount).toLocaleString('en-IN')}</p>
          {l.reason && <p style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>{l.reason}</p>}
          <div style={{ display: 'flex', gap: 6, marginTop: 8, flexWrap: 'wrap' }}>
            {APPROVAL_ROLES.map((r) => (
              <span key={r.key} className="badge" style={{ background: 'var(--color-bg)', border: '1px solid var(--color-border)' }}>
                {t(r.labelKey)}: {statusBadge(l[`${r.key}Status`])}
              </span>
            ))}
          </div>
          <p style={{ fontSize: 11, color: 'var(--color-text-muted)', margin: '8px 0 0' }}>
            {new Date(l.applicationDate || l.createdAt).toLocaleDateString()}
          </p>
        </div>
      ))}

      {tab === 'approvals' && (
        <>
          {approvals.length === 0 && <p style={{ padding: '12px 16px', fontSize: 13, color: 'var(--color-text-muted)' }}>{t('no_approvals')}</p>}
          {approvals.map((l) => (
            <div key={l.id} className="card">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 6 }}>
                <strong style={{ fontSize: 13 }}>{t('loan_no')}: {l.applicationNo}</strong>
                <span className="badge badge-open">{t('pending')}</span>
              </div>
              <p style={{ fontSize: 12, color: 'var(--color-text-muted)', margin: '6px 0 0' }}>
                {t('applicant')}: {l.empName} · {l.empNo} · {l.dept}
              </p>
              <p style={{ fontSize: 13, margin: '6px 0 0' }}>{t('loan_amount')}: ₹{Number(l.amount).toLocaleString('en-IN')}</p>
              {l.reason && <p style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>{t('loan_reason_label')}: {l.reason}</p>}
              <p style={{ fontSize: 11, color: 'var(--color-text-muted)', margin: '6px 0 0' }}>
                {t('current_stage')}: {t(String(l.currentStage || '').toLowerCase())}
              </p>
              {l.viewerTurn !== true && (
                <p style={{ fontSize: 12, fontWeight: 700, color: 'var(--color-primary)', margin: '8px 0 0' }}>
                  {t('awaiting_your_step')}
                </p>
              )}
              <div style={{ display: 'flex', gap: 8, marginTop: 10 }}>
                <button className="btn btn-primary" style={{ flex: 1 }} disabled={l.viewerTurn !== true} onClick={() => review(l, 'APPROVED')}>{t('approve')}</button>
                <button className="btn btn-outline" style={{ flex: 1, color: 'var(--color-danger)' }} disabled={l.viewerTurn !== true} onClick={() => review(l, 'REJECTED')}>{t('reject')}</button>
              </div>
            </div>
          ))}
        </>
      )}

      {tab === 'records' && isAdmin && (
        <BulkDeleteBar
          total={records.length}
          selectedCount={bulk.selectedCount}
          allSelected={bulk.allSelected}
          deleting={bulk.deleting}
          onToggleAll={bulk.toggleAll}
          onDelete={removeSelectedLoans}
        />
      )}
      {tab === 'records' && records.length === 0 && <p style={{ padding: '12px 16px', fontSize: 13, color: 'var(--color-text-muted)' }}>{t('no_loan_records')}</p>}
      {tab === 'records' && records.map((l) => (
        <div key={l.id} className="card" style={bulk.selectedIds.has(l.id) ? { outline: '2px solid var(--color-primary)' } : undefined}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 6 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              {isAdmin && (
                <input
                  type="checkbox"
                  checked={bulk.selectedIds.has(l.id)}
                  onChange={() => bulk.toggleOne(l.id)}
                  aria-label={`Select loan ${l.applicationNo}`}
                  title="Select loan record"
                  disabled={bulk.deleting}
                />
              )}
              <strong style={{ fontSize: 13 }}>{t('loan_no')}: {l.applicationNo}</strong>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              {statusBadge(l.status)}
              {isAdmin && (
                <button className="btn btn-outline" style={{ fontSize: 11, padding: '4px 8px', color: 'var(--color-danger)' }}
                        onClick={() => removeLoan(l)} title="Delete loan record" disabled={bulk.deleting}>
                  <Trash2 size={13} />
                </button>
              )}
            </div>
          </div>
          <p style={{ fontSize: 12, color: 'var(--color-text-muted)', margin: '6px 0 0' }}>
            {t('applicant')}: {l.empName} · {l.empNo} · {l.dept}
          </p>
          <p style={{ fontSize: 13, margin: '6px 0 0' }}>{t('loan_amount')}: ₹{Number(l.amount).toLocaleString('en-IN')}</p>
          <div style={{ display: 'flex', gap: 6, marginTop: 8, flexWrap: 'wrap' }}>
            {APPROVAL_ROLES.map((r) => (
              <span key={r.key} className="badge" style={{ background: 'var(--color-bg)', border: '1px solid var(--color-border)' }}>
                {t(r.labelKey)}: {statusBadge(l[`${r.key}Status`])}
              </span>
            ))}
          </div>
        </div>
      ))}
    </div>
  )
}

const labelStyle = { fontSize: 11, fontWeight: 700, color: 'var(--color-text-muted)', display: 'block', marginBottom: 4 }
