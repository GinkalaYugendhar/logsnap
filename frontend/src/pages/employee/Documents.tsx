import { api } from '../../lib/api';
import { useCurrentUser } from '../../lib/auth';
import { useAsync } from '../../lib/hooks';
import { Link } from '../../lib/router';
import { Async, Button, Card, Empty, PageHead } from '../../components/ui';
import { formatDate, formatINR } from '../../lib/format';
import type { Slip } from '../../types/api';

/** Documents generated from your own records: an employment summary and your published payslips. */
export default function Documents() {
  const user = useCurrentUser();
  const slips = useAsync(() => api.get<Slip[]>('/api/salary/payslips'));
  return (
    <>
      <PageHead title="Documents" subtitle="Records generated from your employment data." />
      <div className="grid cols-2">
        <Card title="Employment summary" actions={<Button size="sm" className="no-print" onClick={() => window.print()}>Print</Button>}>
          <dl className="kv print-area">
            <dt>Name</dt><dd>{user.firstName} {user.lastName}</dd>
            <dt>Employee ID</dt><dd>{user.employeeCode}</dd>
            <dt>Designation</dt><dd>{user.designation || '-'}</dd>
            <dt>Department</dt><dd>{user.department || '-'}</dd>
            <dt>Date of joining</dt><dd>{formatDate(user.dateOfJoining)}</dd>
            <dt>Generated on</dt><dd>{formatDate(new Date())}</dd>
          </dl>
        </Card>
        <Card title="Payslips" className="no-print">
          <Async state={slips} empty={<Empty icon="💸" title="No payslips yet">Payslips appear here once payroll is published.</Empty>}>
            {(rows) => (
              <ul className="list">
                {rows.map((s) => (
                  <li key={s.id} className="row between">
                    <span><strong>{s.period}</strong><br /><span className="muted small">Net {formatINR(s.netPay)}</span></span>
                    <Link className="btn sm secondary" to="/employee/salary">Open</Link>
                  </li>
                ))}
              </ul>
            )}
          </Async>
        </Card>
      </div>
      <p className="small muted no-print">Need an official letter? Raise a request under <Link to="/employee/requests">Requests</Link>.</p>
    </>
  );
}
