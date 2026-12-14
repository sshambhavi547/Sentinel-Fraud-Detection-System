const RISK_COLOR = {
  LOW: '#34d399',
  MEDIUM: '#ffb020',
  HIGH: '#ff5d5d',
  CRITICAL: '#ff3d71',
};

export default function PulseStrip({ pulses }) {
  return (
    <div className="pulse-strip" aria-hidden="true">
      {pulses.map((p, i) => (
        <div
          key={i}
          className="pulse-bar"
          style={{
            height: `${Math.max(6, p.finalScore * 40)}px`,
            background: RISK_COLOR[p.riskLevel] || '#566082',
          }}
        />
      ))}
    </div>
  );
}
