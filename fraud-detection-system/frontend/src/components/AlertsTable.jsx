export default function AlertsTable({ alerts, onReview }) {
  return (
    <div className="pane">
      <div className="pane-header">
        <div className="pane-title">Analyst Review Queue</div>
        <div className="pane-sub">{alerts.length} flagged</div>
      </div>
      <div className="alerts-list">
        {alerts.length === 0 && (
          <div className="empty-state">No alerts yet — clean feed.</div>
        )}
        {alerts.map((a) => (
          <div className="alert-card" key={a.id}>
            <div className="alert-top">
              <div className="ledger-id">{a.txnId} · {a.userId}</div>
              <div className={`risk-pill ${a.riskLevel}`}>{a.riskLevel}</div>
            </div>
            <div className="ledger-merchant">{a.merchant} — {formatCurrency(a.amount)}</div>
            <div className="alert-flags">
              {(a.ruleFlags || '').split(',').filter(Boolean).map((f) => (
                <span className="flag-chip" key={f}>{f.replaceAll('_', ' ')}</span>
              ))}
              {!a.ruleFlags && <span className="flag-chip">ML MODEL FLAG</span>}
            </div>
            <div className="alert-top" style={{ marginBottom: 0 }}>
              <span className={`status-tag ${a.status}`}>{a.status.replaceAll('_', ' ')}</span>
              {a.status === 'PENDING_REVIEW' && (
                <div className="alert-actions">
                  <button className="btn confirm" onClick={() => onReview(a.id, 'CONFIRMED_FRAUD')}>
                    Confirm fraud
                  </button>
                  <button className="btn dismiss" onClick={() => onReview(a.id, 'FALSE_POSITIVE')}>
                    Mark false positive
                  </button>
                </div>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

function formatCurrency(amount) {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(amount);
}
