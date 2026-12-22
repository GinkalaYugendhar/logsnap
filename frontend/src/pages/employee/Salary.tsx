import { useState } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Modal, PageHead, Select, Stat, Tabs } from '../../components/ui';
import { financialYearOf, formatDateTime, formatINR } from '../../lib/format';
import { BarChart } from '../../components/charts';
import type { Slip, YtdReport } from '../../types/api';

/** The current financial year and the two before it, as '2026-27' labels. */
export function fyOptions(now: Date = new Date()): string[] {
  const start = Number(financialYearOf(now).slice(0, 4));
  return [start, start - 1, start - 2].map((y) => `${y}-${String((y + 1) % 100).padStart(2, '0')}`);
}

function Row({ label, value, strong }: { label: string; value: number; strong?: boolean }) {
  return <tr className={strong ? 'total' : ''}><td>{label}</td><td>{formatINR(value, { precise: true })}</td></tr>;
}

export function Payslip({ slip }: { slip: Slip }) {
  return (
    <div className="slip print-area">
      <div className="row between">
        <div><h2>Payslip · {slip.period}</h2><p className="muted small">LogSnap Technologies Pvt. Ltd.</p></div>
        <span className="badge primary">{slip.employeeCode}</span>
      </div>
      <div className="grid cols-2 small">
        <div><span className="muted">Employee</span><br /><strong>{slip.employeeName}</strong></div>
        <div><span className="muted">Designation</span><br /><strong>{slip.designation || '-'}</strong></div>
        <div><span className="muted">Department</span><br /><strong>{slip.department || '-'}</strong></div>
        <div><span className="muted">Days in month / LOP</span><br /><strong>{slip.daysInMonth} / {slip.lopDays}</strong></div>
      </div>
      <div className="grid cols-2">
        <table><thead><tr><th>Earnings</th><th>Amount</th></tr></thead><tbody>
          <Row label="Basic" value={slip.basic} /><Row label="House rent allowance" value={slip.hra} />
          <Row label="Special allowance" value={slip.specialAllowance} /><Row label="Gross earnings" value={slip.gross} strong />
        </tbody></table>
        <table><thead><tr><th>Deductions</th><th>Amount</th></tr></thead><tbody>
          <Row label="Provident fund" value={slip.pf} /><Row label="Professional tax" value={slip.professionalTax} />
          <Row label="Income tax (TDS)" value={slip.incomeTax} /><Row label="Loss of pay" value={slip.lopDeduction} />
          <Row label="Total deductions" value={slip.totalDeductions} strong />
        </tbody></table>
      </div>
      <div className="card" style={{ background: 'var(--primary-soft)' }}>
        <div className="row between"><strong>Net pay</strong><span className="stat"><span className="value">{formatINR(slip.netPay, { precise: true })}</span></span></div>
      </div>
      <p className="small muted">Generated {formatDateTime(slip.generatedAt)}. This is a system generated payslip and does not require a signature.</p>
    </div>
  );
}

type SalaryTab = 'payslips' | 'ytd';

export default function Salary() {
  const [tab, setTab] = useState<SalaryTab>('payslips');
  const [fy, setFy] = useState(fyOptions()[0]);
  const slips = useAsync(() => api.get<Slip[]>('/api/salary/payslips'));
  const ytd = useAsync(() => api.get<YtdReport>('/api/salary/ytd', { fy }), [fy]);
  const [selected, setSelected] = useState<Slip | null>(null);

  return (
    <>
      <PageHead title="Salary" subtitle="Payslips and year-to-date earnings.">
        <Tabs<SalaryTab> value={tab} onChange={setTab} tabs={[{ value: 'payslips', label: 'Payslips' }, { value: 'ytd', label: 'Year to date' }]} />
      </PageHead>
      {tab === 'payslips' && (
        <Card>
          <Async state={slips} empty={<Empty icon="💸" title="No payslips published yet">Payslips appear here once payroll is published.</Empty>}>
            {(rows) => (
              <DataTable<Slip> rows={rows} columns={[
                { key: 'period', header: 'Month', render: (r) => <strong>{r.period}</strong> },
                { key: 'gross', header: 'Gross', align: 'right', render: (r) => formatINR(r.gross) },
                { key: 'ded', header: 'Deductions', align: 'right', render: (r) => formatINR(r.totalDeductions) },
                { key: 'net', header: 'Net pay', align: 'right', render: (r) => <strong>{formatINR(r.netPay)}</strong> },
                { key: 'a', header: '', align: 'right', render: (r) => <Button size="sm" variant="secondary" onClick={() => setSelected(r)}>View</Button> },
              ]} />
            )}
          </Async>
        </Card>
      )}
      {tab === 'ytd' && (
        <>
          <div style={{ maxWidth: 220 }}><Select id="fy" label="Financial year" value={fy} onChange={(e) => setFy(e.target.value)} options={fyOptions().map((v) => ({ value: v, label: `FY ${v}` }))} /></div>
          <Async state={ytd}>
            {(r) => (
              <>
                <div className="grid cols-4 keep2">
                  <Card><Stat label="Gross earnings" value={formatINR(r.totalGross)} /></Card>
                  <Card><Stat label="Deductions" value={formatINR(r.totalDeductions)} /></Card>
                  <Card><Stat label="Income tax (TDS)" value={formatINR(r.totalIncomeTax)} /></Card>
                  <Card><Stat label="Net pay" value={formatINR(r.totalNet)} /></Card>
                </div>
                <Card title="Net pay by month">
                  <BarChart title="Net pay by month" data={r.months.map((m) => ({ label: m.period.slice(0, 3), value: Number(m.netPay) }))} />
                </Card>
              </>
            )}
          </Async>
        </>
      )}
      {selected && (
        <Modal title="Payslip" onClose={() => setSelected(null)} footer={<><Button variant="secondary" onClick={() => setSelected(null)}>Close</Button><Button onClick={() => window.print()}>Print / save as PDF</Button></>}>
          <Payslip slip={selected} />
        </Modal>
      )}
    </>
  );
}
