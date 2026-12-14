const BASE_URL = `${import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'}/api`;

export async function fetchSummary() {
  const res = await fetch(`${BASE_URL}/stats/summary`);
  if (!res.ok) throw new Error('Failed to fetch summary');
  return res.json();
}

export async function fetchRecentTransactions() {
  const res = await fetch(`${BASE_URL}/transactions/recent`);
  if (!res.ok) throw new Error('Failed to fetch transactions');
  return res.json();
}

export async function fetchAlerts() {
  const res = await fetch(`${BASE_URL}/alerts`);
  if (!res.ok) throw new Error('Failed to fetch alerts');
  return res.json();
}

export async function reviewAlert(id, status) {
  const res = await fetch(`${BASE_URL}/alerts/${id}/review`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ status, reviewedBy: 'analyst-01' }),
  });
  if (!res.ok) throw new Error('Failed to review alert');
  return res.json();
}
