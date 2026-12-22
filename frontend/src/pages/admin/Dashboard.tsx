import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Link } from '../../lib/router';
import { Async, Card, PageHead, Stat } from '../../components/ui';
import { BarChart, DonutChart, LineChart } from '../../components/charts';
import { compactINR } from '../../lib/format';
import type { AdminStats } from '../../types/api';

export default function Dashboard() {
  const state = useAsync(() => api.get<AdminStats>('/api/admin/stats'));
  return (
    <>
      <PageHead title="HR dashboard" subtitle="A live view of your workforce." />
      <Async state={state}>
        {(s) => (
          <>
            <div className="grid cols-4 keep2">
              <Card><Stat label="Active employees" value={s.activeEmployees} hint={`${s.totalEmployees} total · ${s.departments} departments`} /></Card>
              <Card><Stat label="Present today" value={s.presentToday} hint={s.activeEmployees ? `${Math.round((s.presentToday / s.activeEmployees) * 100)}% of workforce` : ''} /></Card>
              <Card><Stat label="On leave today" value={s.onLeaveToday} /></Card>
              <Card><Stat label="Needs your attention" value={s.pendingLeaves + s.openRequests} hint={`${s.pendingLeaves} leave · ${s.openRequests} requests`} /></Card>
            </div>
            <div className="grid cols-2">
              <Card title="Attendance, last 7 days"><LineChart title="Employees present per day" data={s.attendanceTrend} format={(n) => String(Math.round(n))} /></Card>
              <Card title="Net payroll, last 6 months"><BarChart title="Net payroll by month" data={s.payrollTrend} format={compactINR} /></Card>
              <Card title="Headcount by department"><DonutChart title="Headcount by department" data={s.headcountByDepartment} /></Card>
              <Card title="Approved leave this year (days)"><BarChart title="Approved leave days by type" data={s.leaveByType} format={(n) => String(Math.round(n))} /></Card>
            </div>
            <Card title="Quick actions">
              <div className="row wrap">
                <Link className="btn secondary" to="/admin/leaves">Review leave ({s.pendingLeaves})</Link>
                <Link className="btn secondary" to="/admin/requests">Service requests ({s.openRequests})</Link>
                <Link className="btn secondary" to="/admin/payroll">Run payroll</Link>
                <Link className="btn secondary" to="/admin/announcements">Post announcement</Link>
                <Link className="btn secondary" to="/admin/employees">Add employee</Link>
              </div>
            </Card>
          </>
        )}
      </Async>
    </>
  );
}
