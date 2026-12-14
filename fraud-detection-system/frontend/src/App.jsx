import { useEffect, useRef, useState } from 'react';
import StatsCards from './components/StatsCards';
import PulseStrip from './components/PulseStrip';
import TransactionFeed from './components/TransactionFeed';
import RiskChart from './components/RiskChart';
import AlertsTable from './components/AlertsTable';
import { fetchSummary, fetchRecentTransactions, fetchAlerts, reviewAlert } from './api';
import { connectSocket } from './websocket';

const MAX_LEDGER_ROWS = 40;
const MAX_PULSE_BARS = 60;

export default function App() {
  const [connected, setConnected] = useState(false);
  const [summary, setSummary] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [pulses, setPulses] = useState([]);
  const clientRef = useRef(null);

  useEffect(() => {
    loadInitialData();
    const client = connectSocket({
      onConnect: () => setConnected(true),
      onDisconnect: () => setConnected(false),
      onTransaction: handleIncomingTransaction,
      onAlert: handleIncomingAlert,
    });
    clientRef.current = client;

    // Poll only counters and the alert queue; the ledger is driven by the live WebSocket.
    const pollId = setInterval(refreshSummaryAndAlerts, 8000);

    return () => {
      client.deactivate();
      clearInterval(pollId);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function loadInitialData() {
    try {
      const [s, t, a] = await Promise.all([fetchSummary(), fetchRecentTransactions(), fetchAlerts()]);
      setSummary(s);
      setAlerts(a);
      setTransactions(t.map(toLedgerShape).slice(0, MAX_LEDGER_ROWS));
      setPulses(t.map(toLedgerShape).slice(0, MAX_PULSE_BARS).reverse());
    } catch (err) {
      console.warn('Backend not reachable yet:', err.message);
    }
  }

  async function refreshSummaryAndAlerts() {
    try {
      const [s, a] = await Promise.all([fetchSummary(), fetchAlerts()]);
      setSummary(s);
      setAlerts(a);
    } catch (err) {
      console.warn('Backend not reachable:', err.message);
    }
  }

  function handleIncomingTransaction(txn) {
    setTransactions((prev) => [txn, ...prev].slice(0, MAX_LEDGER_ROWS));
    setPulses((prev) => [...prev, txn].slice(-MAX_PULSE_BARS));
    setSummary((prev) => prev && ({ ...prev, totalTransactions: (prev.totalTransactions ?? 0) + 1 }));
  }

  function handleIncomingAlert(alert) {
    setAlerts((prev) => [alert, ...prev]);
    setSummary((prev) => prev && ({
      ...prev,
      totalAlerts: (prev.totalAlerts ?? 0) + 1,
      pendingReview: (prev.pendingReview ?? 0) + 1,
    }));
  }

  async function handleReview(id, status) {
    try {
      const updated = await reviewAlert(id, status);
      setAlerts((prev) => prev.map((a) => (a.id === id ? updated : a)));
      refreshSummaryAndAlerts();
    } catch (err) {
      console.error('Review failed', err);
    }
  }

  function toLedgerShape(t) {
    return {
      txnId: t.txnId,
      userId: t.userId,
      merchant: t.merchant,
      location: t.location,
      amount: t.amount,
      timestamp: t.timestamp,
      finalScore: t.finalScore ?? 0,
      riskLevel: t.riskLevel ?? 'LOW',
      flags: t.flags ?? '',
    };
  }

  return (
    <div className="console">
      <header className="topbar">
        <div className="brand">
          <div className="brand-mark">SN</div>
          <div className="brand-text">
            <h1>Sentinel</h1>
            <p>Real-Time Fraud Operations Console</p>
          </div>
        </div>
        <div className="conn-status">
          <span className={`dot ${connected ? 'live' : ''}`} />
          {connected ? 'Live stream connected' : 'Connecting…'}
        </div>
      </header>

      <PulseStrip pulses={pulses} />

      <StatsCards summary={summary} />

      <div className="main-grid">
        <TransactionFeed transactions={transactions} />

        <div className="pane">
          <RiskChart distribution={summary?.riskDistribution} />
          <AlertsTable alerts={alerts} onReview={handleReview} />
        </div>
      </div>

      <footer className="footer-note">
        Sentinel Fraud Detection Engine — Kafka Streaming Pipeline · Spring Boot · Random Forest Risk Model · React Console
      </footer>
    </div>
  );
}
