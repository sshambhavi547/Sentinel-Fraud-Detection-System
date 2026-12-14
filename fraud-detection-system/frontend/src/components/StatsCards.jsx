export default function StatsCards({ summary }) {
  const s = summary || {};
  const cards = [
    { label: 'Transactions Scored', value: s.totalTransactions ?? 0, cls: 'blue' },
    { label: 'Alerts Raised', value: s.totalAlerts ?? 0, cls: 'amber' },
    { label: 'Pending Review', value: s.pendingReview ?? 0, cls: 'red' },
    { label: 'Confirmed Fraud', value: s.confirmedFraud ?? 0, cls: 'signal' },
  ];

  return (
    <div className="stat-row">
      {cards.map((c) => (
        <div className="stat-card" key={c.label}>
          <div className="stat-label">{c.label}</div>
          <div className={`stat-value ${c.cls}`}>{formatNumber(c.value)}</div>
        </div>
      ))}
    </div>
  );
}

function formatNumber(n) {
  return new Intl.NumberFormat('en-IN').format(n);
}
