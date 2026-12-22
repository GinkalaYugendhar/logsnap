import { useState } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Modal, PageHead, Select, StatusBadge, useAction } from '../../components/ui';
import { MONTHS, formatDateTime, formatINR } from '../../lib/format';
import { downloadCsv, toCsv } from '../../lib/csv';
import type { CsvColumn } from '../../lib/csv';
import type { Payroll as PayrollRun, Slip } from '../../types/api';

export const SLIP_COLUMNS: ReadonlyArray<CsvColumn<Slip>> = [
  { header: 'Employee code', value: (r) => r.employeeCode },
  { header: 'Employee', value: (r) => r.employeeName },
  { header: 'Department', value: (r) => r.department },
  { header: 'Designation', value: (r) => r.designation },
  { header: 'Period', value: (r) => r.period },
  { header: 'LOP days', value: (r) => r.lopDays },
  { header: 'Basic', value: (r) => r.basic },
  { header: 'HRA', value: (r) => r.hra },
  { header: 'Special allowance', value: (r) => r.specialAllowance },
  { header: 'Gross', value: (r) => r.gross },
  { header: 'PF', value: (r) => r.pf },
  { header: 'Professional tax', value: (r) => r.professionalTax },
  { header: 'Income tax', value: (r) => r.incomeTax },
  { header: 'LOP deduction', value: (r) => r.lopDeduction },
  { header: 'Total deductions', value: (r) => r.totalDeductions },
  { header: 'Net pay', value: (r) => r.netPay },
];

export function slipsFileName(payroll: { year: number; month: number }): string {
  return `payroll-${payroll.year}-${String(payroll.month).padStart(2, '0')}.csv`;
}

function SlipsModal({ payroll, onClose }: { payroll: PayrollRun; onClose: () => void }) {
  const state = useAsync(() => api.get<Slip[]>(`/api/admin/payroll/${payroll.id}/slips`));
  return (
    <Modal title={`Payslips · ${payroll.period}`} onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Close</Button>
        <Button disabled={!state.data?.length} onClick={() => state.data && downloadCsv(slipsFileName(payroll), toCsv(SLIP_COLUMNS, state.data))}>Export CSV</Button></>}>
      <Async state={state} empty={<Empty title="No payslips" />}>
        {(rows) => (
          <DataTable<Slip> rows={rows} columns={[
            { key: 'e', header: 'Employee', render: (r) => (<div><strong>{r.employeeName}</strong><div className="small muted">{r.employeeCode}</div></div>) },
            { key: 'l', header: 'LOP', align: 'right', render: (r) => r.lopDays },
            { key: 'g', header: 'Gross', align: 'right', render: (r) => formatINR(r.gross) },
            { key: 'd', header: 'Deductions', align: 'right', render: (r) => formatINR(r.totalDeductions) },
            { key: 'n', header: 'Net', align: 'right', render: (r) => <strong>{formatINR(r.netPay)}</strong> },
          ]} />
        )}
      </Async>
    </Modal>
  );
}

export default function Payroll() {
  const now = new Date();
  const prev = new Date(now.getFullYear(), now.getMonth() - 1, 1);
  const [month, setMonth] = useState(String(prev.getMonth() + 1));
  const [year, setYear] = useState(String(prev.getFullYear()));
  const state = useAsync(() => api.get<PayrollRun[]>('/api/admin/payroll'));
  const [viewing, setViewing] = useState<PayrollRun | null>(null);
  const { run, busy } = useAction();

  const runPayroll = async () => {
    const r = await run(() => api.post('/api/admin/payroll/run', { month: Number(month), year: Number(year) }), 'Payroll processed. Review it, then publish.');
    if (r.ok) void state.reload();
  };
  const publish = async (p: PayrollRun) => {
    if (!window.confirm(`Publish ${p.period} payroll? Employees will be able to see their payslips.`)) return;
    const r = await run(() => api.post(`/api/admin/payroll/${p.id}/publish`), 'Payroll published');
    if (r.ok) void state.reload();
  };
  const discard = async (p: PayrollRun) => {
    if (!window.confirm(`Discard the unpublished ${p.period} payroll?`)) return;
    const r = await run(() => api.del(`/api/admin/payroll/${p.id}`), 'Payroll discarded');
    if (r.ok) void state.reload();
  };

  const years = [now.getFullYear(), now.getFullYear() - 1, now.getFullYear() - 2].map(String);
  return (
    <>
      <PageHead title="Payroll" subtitle="Process, review and publish monthly payroll." />
      <Card title="Run payroll">
        <div className="row wrap" style={{ alignItems: 'flex-end' }}>
          <Select id="month" label="Month" value={month} onChange={(e) => setMonth(e.target.value)} options={MONTHS.map((m, i) => ({ value: String(i + 1), label: m }))} />
          <Select id="year" label="Year" value={year} onChange={(e) => setYear(e.target.value)} options={years} />
          <Button loading={busy} onClick={runPayroll}>Process payroll</Button>
        </div>
        <p className="small muted" style={{ marginTop: 10 }}>Loss of pay is derived from attendance and approved unpaid leave. Slips stay hidden from employees until you publish.</p>
      </Card>
      <Card title="Payroll history">
        <Async state={state} empty={<Empty icon="💸" title="No payroll processed yet" />}>
          {(rows) => (
            <DataTable<PayrollRun> rows={rows} columns={[
              { key: 'p', header: 'Period', render: (r) => <strong>{r.period}</strong> },
              { key: 'c', header: 'Employees', align: 'right', render: (r) => r.employeeCount },
              { key: 'g', header: 'Gross', align: 'right', render: (r) => formatINR(r.totalGross) },
              { key: 'n', header: 'Net', align: 'right', render: (r) => <strong>{formatINR(r.totalNet)}</strong> },
              { key: 's', header: 'Status', render: (r) => (<div><StatusBadge status={r.status} /><div className="small muted">{formatDateTime(r.publishedAt || r.processedAt)}</div></div>) },
              { key: 'a', header: '', align: 'right', render: (r) => (
                <div className="row" style={{ justifyContent: 'flex-end' }}>
                  <Button size="sm" variant="secondary" onClick={() => setViewing(r)}>Slips</Button>
                  {r.status === 'PROCESSED' && <Button size="sm" variant="ok" disabled={busy} onClick={() => publish(r)}>Publish</Button>}
                  {r.status === 'PROCESSED' && <Button size="sm" variant="ghost" disabled={busy} onClick={() => discard(r)}>Discard</Button>}
                </div>) },
            ]} />
          )}
        </Async>
      </Card>
      {viewing && <SlipsModal payroll={viewing} onClose={() => setViewing(null)} />}
    </>
  );
}
