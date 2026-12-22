import { useCurrentUser } from '../../lib/auth';
import { api } from '../../lib/api';
import { useAsync, useClock } from '../../lib/hooks';
import { Link } from '../../lib/router';
import { AnnouncementItem } from '../../components/Announcements';
import { Async, Button, Card, Empty, PageHead, Progress, Stat, useAction } from '../../components/ui';
import { formatDate, formatINR, formatTime, greeting, minutesToHM, titleCase } from '../../lib/format';
import type { AttendanceToday, EmployeeDashboard } from '../../types/api';

function SwipeCard({ today, onChange }: { today: AttendanceToday; onChange: () => Promise<void> }) {
  const now = useClock();
  const { run, busy } = useAction();
  const entry = today.entry;
  const act = (kind: 'check-in' | 'check-out') =>
    run(async () => { await api.post(`/api/attendance/${kind}`); await onChange(); },
      kind === 'check-in' ? 'Checked in. Have a great day!' : 'Checked out. See you tomorrow!');
  return (
    <Card title="Attendance">
      <div className="swipe">
        <div className="clock" aria-label="Current time">{now.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', second: '2-digit' })}</div>
        <div className="muted">{now.toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' })}</div>
        {!today.checkedIn && <Button loading={busy} onClick={() => act('check-in')}>Swipe in</Button>}
        {today.checkedIn && !today.checkedOut && <Button variant="danger" loading={busy} onClick={() => act('check-out')}>Swipe out</Button>}
        {today.checkedOut && <span className="badge ok">Day complete · {minutesToHM(entry?.workMinutes)}</span>}
        {entry && (
          <div className="small muted">In {formatTime(entry.checkIn)}{entry.checkOut ? ` · Out ${formatTime(entry.checkOut)}` : ' · still working'}</div>
        )}
      </div>
    </Card>
  );
}

export default function Home() {
  const user = useCurrentUser();
  const state = useAsync(() => api.get<EmployeeDashboard>('/api/employee/dashboard'));
  return (
    <>
      <PageHead title={`${greeting()}, ${user.firstName}`} subtitle="Here is what is happening today." />
      <Async state={state}>
        {(d) => (
          <>
            <div className="grid cols-4 keep2">
              <Card><Stat label="Pending leave requests" value={d.pendingLeaves} /></Card>
              <Card><Stat label="Open requests" value={d.openRequests} /></Card>
              <Card><Stat label="Kudos received" value={d.kudosReceived} hint="from your colleagues" /></Card>
              <Card><Stat label="Latest net pay" value={d.latestPayslip ? formatINR(d.latestPayslip.netPay) : '-'} hint={d.latestPayslip?.period} /></Card>
            </div>
            <div className="grid split">
              <div className="stack">
                {d.announcements.length > 0 && (
                  <Card title="Announcements" actions={<Link to="/employee/engage">View all</Link>}>
                    <div className="list">
                      {d.announcements.map((a) => <AnnouncementItem key={a.id} a={a} />)}
                    </div>
                  </Card>
                )}
                <Card title="Leave balances" actions={<Link className="btn sm secondary" to="/employee/leave">Apply for leave</Link>}>
                  <div className="grid cols-3">
                    {d.leaveBalances.filter((b) => b.quota !== null).map((b) => (
                      <div key={b.leaveType} className="stack sm">
                        <div className="row between"><strong>{titleCase(b.leaveType)}</strong><span className="small muted">{b.available} left</span></div>
                        <Progress value={b.used + b.pending} max={b.quota ?? 0} />
                        <span className="small muted">{b.used} used{b.pending ? ` · ${b.pending} pending` : ''} of {b.quota}</span>
                      </div>
                    ))}
                  </div>
                </Card>
                <Card title="Upcoming holidays" actions={<Link to="/employee/holidays">View all</Link>}>
                  {d.upcomingHolidays.length === 0 ? <Empty icon="🏖️" title="No upcoming holidays" /> : (
                    <div className="list">
                      {d.upcomingHolidays.map((h) => (
                        <div key={h.id} className="row between">
                          <div><strong>{h.name}</strong><div className="small muted">{h.dayOfWeek}</div></div>
                          <span className="badge primary">{formatDate(h.date, { day: '2-digit', month: 'short' })}</span>
                        </div>
                      ))}
                    </div>
                  )}
                </Card>
              </div>
              <div className="stack">
                <SwipeCard today={d.attendanceToday} onChange={state.reload} />
                <Card title="Celebrations">
                  {d.celebrations.length === 0 ? <Empty icon="🎂" title="Nothing this week" /> : (
                    <div className="list">
                      {d.celebrations.map((c) => (
                        <div key={`${c.employeeId}-${c.type}`} className="row between">
                          <div><strong>{c.name}</strong><div className="small muted">{c.type === 'BIRTHDAY' ? 'Birthday' : `${c.years} year${c.years === 1 ? '' : 's'} at LogSnap`}</div></div>
                          <span className="badge">{formatDate(c.date, { day: '2-digit', month: 'short' })}</span>
                        </div>
                      ))}
                    </div>
                  )}
                </Card>
                {d.latestPayslip && (
                  <Card title="Latest payslip" actions={<Link to="/employee/salary">Open</Link>}>
                    <div className="row between"><div><strong>{d.latestPayslip.period}</strong><div className="small muted">Net pay</div></div>
                      <span className="stat"><span className="value" style={{ fontSize: '1.3rem' }}>{formatINR(d.latestPayslip.netPay)}</span></span></div>
                  </Card>
                )}
              </div>
            </div>
          </>
        )}
      </Async>
    </>
  );
}
