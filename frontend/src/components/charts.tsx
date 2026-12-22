import type { LabelValue } from '../types/api';

const COLORS = ['var(--c1)', 'var(--c2)', 'var(--c3)', 'var(--c4)', 'var(--c5)', 'var(--c6)', 'var(--c7)'];

function niceMax(v: number): number {
  if (v <= 0) return 1;
  const p = 10 ** Math.floor(Math.log10(v));
  const n = v / p;
  return (n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10) * p;
}

const compact = (n: number): string =>
  new Intl.NumberFormat('en-IN', { notation: 'compact', maximumFractionDigits: 1 }).format(n);

interface ChartProps {
  data: ReadonlyArray<LabelValue> | null | undefined;
  title: string;
  format?: (n: number) => string;
  height?: number;
}

export function BarChart({ data, title, format = compact, height = 220 }: ChartProps) {
  if (!data?.length) return <p className="muted small">No data to display.</p>;
  const W = 520, H = height, pad = { l: 52, r: 8, t: 10, b: 28 };
  const max = niceMax(Math.max(...data.map((d) => d.value)));
  const bw = (W - pad.l - pad.r) / data.length;
  const y = (v: number) => pad.t + (H - pad.t - pad.b) * (1 - v / max);
  return (
    <svg className="chart" viewBox={`0 0 ${W} ${H}`} role="img" aria-label={title}>
      <title>{title}</title>
      {[0, 0.2, 0.4, 0.6, 0.8, 1].map((t) => (
        <g key={t}>
          <line className="grid-line" x1={pad.l} x2={W - pad.r} y1={y(max * t)} y2={y(max * t)} />
          <text x={pad.l - 6} y={y(max * t) + 4} textAnchor="end">{format(max * t)}</text>
        </g>
      ))}
      {data.map((d, i) => {
        const w = Math.min(34, bw * 0.62);
        const x = pad.l + i * bw + (bw - w) / 2;
        return (
          <g key={d.label}>
            <rect x={x} y={y(d.value)} width={w} height={Math.max(0, H - pad.b - y(d.value))} rx="5" fill="var(--c1)">
              <title>{`${d.label}: ${format(d.value)}`}</title>
            </rect>
            <text x={x + w / 2} y={H - 9} textAnchor="middle">{d.label.length > 9 ? `${d.label.slice(0, 8)}…` : d.label}</text>
          </g>
        );
      })}
    </svg>
  );
}

export function LineChart({ data, title, format = compact, height = 220 }: ChartProps) {
  if (!data?.length) return <p className="muted small">No data to display.</p>;
  const W = 520, H = height, pad = { l: 52, r: 14, t: 12, b: 28 };
  const max = niceMax(Math.max(...data.map((d) => d.value)));
  const step = data.length > 1 ? (W - pad.l - pad.r) / (data.length - 1) : 0;
  const pts = data.map((d, i): [number, number] => [pad.l + i * step, pad.t + (H - pad.t - pad.b) * (1 - d.value / max)]);
  const line = pts.map((p, i) => `${i ? 'L' : 'M'}${p[0].toFixed(1)} ${p[1].toFixed(1)}`).join(' ');
  const area = `${line} L${pts[pts.length - 1][0].toFixed(1)} ${H - pad.b} L${pts[0][0].toFixed(1)} ${H - pad.b} Z`;
  const gy = (t: number) => pad.t + (H - pad.t - pad.b) * (1 - t);
  return (
    <svg className="chart" viewBox={`0 0 ${W} ${H}`} role="img" aria-label={title}>
      <title>{title}</title>
      {[0, 0.5, 1].map((t) => (
        <g key={t}>
          <line className="grid-line" x1={pad.l} x2={W - pad.r} y1={gy(t)} y2={gy(t)} />
          <text x={pad.l - 6} y={gy(t) + 4} textAnchor="end">{format(max * t)}</text>
        </g>
      ))}
      <path d={area} fill="var(--c1)" opacity="0.12" />
      <path d={line} fill="none" stroke="var(--c1)" strokeWidth="2.5" strokeLinejoin="round" strokeLinecap="round" />
      {pts.map((p, i) => (
        <g key={data[i].label}>
          <circle cx={p[0]} cy={p[1]} r="4" fill="var(--surface)" stroke="var(--c1)" strokeWidth="2.5">
            <title>{`${data[i].label}: ${format(data[i].value)}`}</title>
          </circle>
          <text x={p[0]} y={H - 9} textAnchor="middle">{data[i].label}</text>
        </g>
      ))}
    </svg>
  );
}

export function DonutChart({ data, title, size = 180 }: { data: ReadonlyArray<LabelValue> | null | undefined; title: string; size?: number }) {
  const total = data?.reduce((s, d) => s + d.value, 0) ?? 0;
  if (!data || !total) return <p className="muted small">No data to display.</p>;
  const r = 70, c = 2 * Math.PI * r;
  let offset = 0;
  return (
    <div className="row wrap" style={{ justifyContent: 'center', gap: 20 }}>
      <svg viewBox="0 0 200 200" width={size} height={size} role="img" aria-label={title}>
        <title>{title}</title>
        <g transform="rotate(-90 100 100)">
          {data.map((d, i) => {
            const len = (d.value / total) * c;
            const seg = (
              <circle key={d.label} cx="100" cy="100" r={r} fill="none" stroke={COLORS[i % COLORS.length]} strokeWidth="26"
                strokeDasharray={`${len} ${c - len}`} strokeDashoffset={-offset}><title>{`${d.label}: ${d.value}`}</title></circle>
            );
            offset += len;
            return seg;
          })}
        </g>
        <text x="100" y="98" textAnchor="middle" style={{ fontSize: 26, fontWeight: 800, fill: 'var(--text)' }}>{total}</text>
        <text x="100" y="118" textAnchor="middle" style={{ fontSize: 11, fill: 'var(--muted)' }}>total</text>
      </svg>
      <ul className="legend" style={{ listStyle: 'none', padding: 0, margin: 0, display: 'grid', gap: 6 }}>
        {data.map((d, i) => (
          <li key={d.label}><i style={{ background: COLORS[i % COLORS.length] }} />{d.label} <strong style={{ color: 'var(--text)' }}>{d.value}</strong></li>
        ))}
      </ul>
    </div>
  );
}
