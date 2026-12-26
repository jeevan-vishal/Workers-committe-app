export default function Leave() {
  return (
    <div className="app-shell">
      <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <a href="https://hrisone-msgi.mindeservices.com/ecdm/home" target="_blank" rel="noreferrer"
           className="btn btn-accent btn-block" style={{ textDecoration: 'none', textAlign: 'center' }}>
          Open HRIS Leave Portal
        </a>
        <div style={{ fontSize: 12, color: 'var(--color-text-muted)', textAlign: 'center' }}>
          Use the HRIS portal for official leave requests.
        </div>
      </div>
    </div>
  )
}