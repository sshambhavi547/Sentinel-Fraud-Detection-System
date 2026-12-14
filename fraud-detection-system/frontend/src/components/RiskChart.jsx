import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts';

const RISK_COLOR = {
  LOW: '#34d399',
  MEDIUM: '#ffb020',
  HIGH: '#ff5d5d',
  CRITICAL: '#ff3d71',
};

export default function RiskChart({ distribution }) {
  const data = Object.entries(distribution || {}).map(([level, count]) => ({ level, count }));

  return (
    <div className="chart-box">
      <div className="pane-sub" style={{ marginBottom: 10 }}>RISK LEVEL DISTRIBUTION</div>
      <ResponsiveContainer width="100%" height={160}>
        <BarChart data={data} margin={{ top: 4, right: 8, left: -20, bottom: 0 }}>
          <XAxis
            dataKey="level"
            tick={{ fill: '#8892ab', fontSize: 10, fontFamily: 'IBM Plex Mono' }}
            axisLine={{ stroke: '#212c47' }}
            tickLine={false}
          />
          <YAxis
            tick={{ fill: '#8892ab', fontSize: 10, fontFamily: 'IBM Plex Mono' }}
            axisLine={false}
            tickLine={false}
          />
          <Tooltip
            contentStyle={{ background: '#121a2c', border: '1px solid #212c47', borderRadius: 8, fontSize: 12 }}
            labelStyle={{ color: '#e8ecf7' }}
            cursor={{ fill: 'rgba(255,255,255,0.03)' }}
          />
          <Bar dataKey="count" radius={[4, 4, 0, 0]}>
            {data.map((entry) => (
              <Cell key={entry.level} fill={RISK_COLOR[entry.level] || '#566082'} />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
