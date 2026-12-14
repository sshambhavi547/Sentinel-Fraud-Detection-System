export default function TransactionFeed({ transactions }) {
  return (
    <div className="pane">
      <div className="pane-header">
        <div className="pane-title">Live Transaction Ledger</div>
        <div className="pane-sub">{transactions.length} in view</div>
      </div>
      <div className="ledger">
        {transactions.length === 0 && (
          <div className="empty-state">Waiting for transaction stream…</div>
        )}
        {transactions.map((t) => (
          <div className={`ledger-row risk-${t.riskLevel}`} key={t.txnId + t.timestamp}>
            <div className="ledger-id">{t.txnId}</div>
            <div className="ledger-main">
              <div className="ledger-merchant">{t.merchant} · {t.userId}</div>
              <div className="ledger-meta">
                {t.location} · {formatTime(t.timestamp)}
                {t.flags ? ` · ${t.flags.replaceAll(',', ' · ')}` : ''}
              </div>
            </div>
            <div className="ledger-amount">{formatCurrency(t.amount)}</div>
            <div className={`risk-pill ${t.riskLevel}`}>{t.riskLevel} · {Math.round(t.finalScore * 100)}%</div>
          </div>
        ))}
      </div>
    </div>
  );
}

function formatCurrency(amount) {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(amount);
}

function formatTime(ts) {
  try {
    return new Date(ts).toLocaleTimeString('en-IN', { hour12: false });
  } catch {
    return '';
  }
}
