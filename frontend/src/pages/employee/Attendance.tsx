import { useState } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, PageHead, Stat, StatusBadge } from '../../components/ui';
import { MONTHS, formatDate, formatTime, minutesToHM, parseDate, toISODate } from '../../lib/format';
import type { AttendanceEntry, AttendanceStatus, AttendanceSummary } from '../../types/api';

const SHORT: Record<AttendanceStatus, string> = { PRESENT: 'P', HALF_DAY: 'HD', ABSENT: 'A', ON_LEAVE: 'L', HOLIDAY: 'H', WEEKEND: 'WO' };
const DOW = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export interface GridCell<E> {
  day: number;
  iso: string;
  entry: E | undefined;
}

/** Calendar cells for a month, Monday first; leading blanks are null. */
export function monthGrid<E extends { date: string }>(year: number, month: number, entries: ReadonlyArray<E>): Array<GridCell<E> | null> {
  const byDate = new Map(entries.map((e) => [e.date, e] as const));
  const first = new Date(year, month - 1, 1);
  const lead = (first.getDay() + 6) % 7;
  const days = new Date(year, month, 0).getDate();
  const cells: Array<GridCell<E> | null> = Array.from({ length: lead }, () => null);
  for (let d = 1; d <= days; d += 1) {
    const iso = toISODate(new Date(year, month - 1, d));
    cells.push({ day: d, iso, entry: byDate.get(iso) });
  }
  return cells;
}

interface YearMonth {
  year: number;
  month: number;
}

export default function Attendance() {
  const now = new Date();
  const [ym, setYm] = useState<YearMonth>({ year: now.getFullYear(), month: now.getMonth() + 1 });
  const state = useAsync(() => api.get<AttendanceSummary>('/api/attendance', { year: ym.year, month: ym.month }), [ym.year, ym.month]);
  const shift = (delta: number) => setYm(({ year, month }) => {
    const d = new Date(year, month - 1 + delta, 1);
    return { year: d.getFullYear(), month: d.getMonth() + 1 };
  });
  const isCurrent = ym.year === now.getFullYear() && ym.month === now.getMonth() + 1;
  const todayIso = toISODate(now);

  return (
    <>
      <PageHead title="Attendance" subtitle="Your daily swipes and monthly summary.">
        <Button variant="secondary" size="sm" onClick={() => shift(-1)} aria-label="Previous month">‹</Button>
        <strong style={{ minWidth: 140, textAlign: 'center' }}>{MONTHS[ym.month - 1]} {ym.year}</strong>
        <Button variant="secondary" size="sm" onClick={() => shift(1)} disabled={isCurrent} aria-label="Next month">›</Button>
      </PageHead>
      <Async state={state}>
        {(s) => (
          <>
            <div className="grid cols-4 keep2">
              <Card><Stat label="Present" value={s.present} hint={`${s.halfDay} half day${s.halfDay === 1 ? '' : 's'}`} /></Card>
              <Card><Stat label="Absent" value={s.absent} /></Card>
              <Card><Stat label="On leave" value={s.onLeave} hint={`${s.holidays} holiday${s.holidays === 1 ? '' : 's'}`} /></Card>
              <Card><Stat label="Hours worked" value={minutesToHM(s.totalWorkMinutes)} /></Card>
            </div>
            <Card title="Calendar">
              <div className="cal" role="grid" aria-label={`Attendance calendar for ${MONTHS[ym.month - 1]} ${ym.year}`}>
                {DOW.map((d) => <div key={d} className="dow">{d}</div>)}
                {monthGrid(ym.year, ym.month, s.entries).map((c, i) => (c ? (
                  <div key={c.iso} role="gridcell" className={`day ${c.entry?.status ?? ''} ${c.iso === todayIso ? 'today' : ''}`}
                    title={c.entry ? `${c.iso}: ${c.entry.status}` : c.iso}>
                    <span>{c.day}</span><span className="tag">{c.entry ? SHORT[c.entry.status] : ''}</span>
                  </div>
                ) : <div key={`b${i}`} className="day blank" />))}
              </div>
              <div className="legend" style={{ marginTop: 14 }}>
                {Object.entries(SHORT).map(([k, v]) => <span key={k}><strong>{v}</strong> {k.replace('_', ' ').toLowerCase()}</span>)}
              </div>
            </Card>
            <Card title="Daily log">
              <DataTable<AttendanceEntry> rowKey={(r) => r.date}
                rows={[...s.entries].filter((e) => e.status !== 'WEEKEND').reverse()}
                columns={[
                  { key: 'date', header: 'Date', render: (r) => formatDate(parseDate(r.date), { weekday: 'short', day: '2-digit', month: 'short' }) },
                  { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
                  { key: 'in', header: 'Check in', render: (r) => formatTime(r.checkIn) },
                  { key: 'out', header: 'Check out', render: (r) => formatTime(r.checkOut) },
                  { key: 'hrs', header: 'Hours', align: 'right', render: (r) => minutesToHM(r.workMinutes) },
                ]} />
            </Card>
          </>
        )}
      </Async>
    </>
  );
}
