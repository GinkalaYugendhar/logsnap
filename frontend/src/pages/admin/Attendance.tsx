import { useState } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Card, DataTable, Empty, Input, PageHead, Stat, StatusBadge } from '../../components/ui';
import { formatTime, minutesToHM, toISODate } from '../../lib/format';
import type { AttendanceEntry, AttendanceStatus } from '../../types/api';

export function tally(rows: ReadonlyArray<{ status: AttendanceStatus }>): Record<AttendanceStatus, number> {
  const t: Record<AttendanceStatus, number> = { PRESENT: 0, HALF_DAY: 0, ABSENT: 0, ON_LEAVE: 0, HOLIDAY: 0, WEEKEND: 0 };
  rows.forEach((r) => { t[r.status] += 1; });
  return t;
}

export default function AdminAttendance() {
  const [date, setDate] = useState(toISODate(new Date()));
  const state = useAsync(() => api.get<AttendanceEntry[]>('/api/admin/attendance', { date }), [date]);
  return (
    <>
      <PageHead title="Attendance" subtitle="Who is in, who is out and who is away.">
        <div><Input id="date" aria-label="Date" type="date" max={toISODate(new Date())} value={date} onChange={(e) => e.target.value && setDate(e.target.value)} /></div>
      </PageHead>
      <Async state={state}>
        {(rows) => {
          const t = tally(rows);
          return (
            <>
              <div className="grid cols-4 keep2">
                <Card><Stat label="Present" value={t.PRESENT + t.HALF_DAY} hint={`${t.HALF_DAY} half day`} /></Card>
                <Card><Stat label="Absent" value={t.ABSENT} /></Card>
                <Card><Stat label="On leave" value={t.ON_LEAVE} /></Card>
                <Card><Stat label="Holiday / weekend" value={t.HOLIDAY + t.WEEKEND} /></Card>
              </div>
              <Card>
                <DataTable<AttendanceEntry> rows={rows} rowKey={(r) => r.employeeId} empty={<Empty icon="🕒" title="No attendance data for this date" />} columns={[
                  { key: 'n', header: 'Employee', render: (r) => (<div><strong>{r.employeeName}</strong><div className="small muted">{r.employeeCode}</div></div>) },
                  { key: 's', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
                  { key: 'i', header: 'Check in', render: (r) => formatTime(r.checkIn) },
                  { key: 'o', header: 'Check out', render: (r) => formatTime(r.checkOut) },
                  { key: 'h', header: 'Hours', align: 'right', render: (r) => minutesToHM(r.workMinutes) },
                ]} />
              </Card>
            </>
          );
        }}
      </Async>
    </>
  );
}
