import { useState } from 'react';
import type { FormEvent } from 'react';
import { api, fieldErrorsOf } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Input, Modal, PageHead, Progress, Select, StatusBadge, Textarea, useAction } from '../../components/ui';
import type { FormChange } from '../../components/ui';
import { MONTHS, formatDate, titleCase, toISODate } from '../../lib/format';
import { cellState, leaveDayCount, leaveMonthGrid } from '../../lib/calendar';
import type { FieldErrors, Holiday, LeaveApplyRequest, LeaveBalance, LeaveRequest, LeaveType } from '../../types/api';

const TYPES: ReadonlyArray<LeaveType> = ['CASUAL', 'SICK', 'EARNED', 'UNPAID'];

export function validateLeave(f: { startDate: string; endDate: string; reason: string }): FieldErrors {
  const errors: FieldErrors = {};
  if (!f.startDate) errors.startDate = 'Choose a start date';
  if (!f.endDate) errors.endDate = 'Choose an end date';
  if (f.startDate && f.endDate && f.endDate < f.startDate) errors.endDate = 'End date cannot be before the start date';
  if (!f.reason.trim()) errors.reason = 'Please give a short reason';
  return errors;
}

function ApplyModal({ balances, onClose, onDone }: { balances: LeaveBalance[]; onClose: () => void; onDone: () => void }) {
  const today = toISODate(new Date());
  const [f, setF] = useState<LeaveApplyRequest>({ leaveType: 'CASUAL', startDate: today, endDate: today, reason: '' });
  const [errors, setErrors] = useState<FieldErrors>({});
  const { run, busy } = useAction();
  const set = (k: keyof LeaveApplyRequest) => (e: FormChange) => setF((s) => ({ ...s, [k]: e.target.value }));
  const bal = balances.find((b) => b.leaveType === f.leaveType);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const v = validateLeave(f);
    setErrors(v);
    if (Object.keys(v).length) return;
    const r = await run(() => api.post('/api/leaves', f), 'Leave request submitted');
    if (r.ok) { onDone(); onClose(); } else setErrors(fieldErrorsOf(r.error));
  };

  return (
    <Modal title="Apply for leave" onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="leave-form" loading={busy}>Submit request</Button></>}>
      <form id="leave-form" className="form-grid" onSubmit={submit} noValidate>
        <Select id="leaveType" full label="Leave type" value={f.leaveType} onChange={set('leaveType')} options={TYPES} />
        {bal && bal.available !== null && <div className="full alert info small">You have {bal.available} {titleCase(f.leaveType)} day(s) available this year.</div>}
        <Input id="startDate" label="From" type="date" value={f.startDate} onChange={set('startDate')} error={errors.startDate} />
        <Input id="endDate" label="To" type="date" min={f.startDate} value={f.endDate} onChange={set('endDate')} error={errors.endDate} />
        <Textarea id="reason" full label="Reason" maxLength={500} value={f.reason} onChange={set('reason')} error={errors.reason} />
        <p className="full small muted">Weekends and company holidays are not counted. The exact number of days is calculated when you submit.</p>
      </form>
    </Modal>
  );
}

const DOW = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
const STATE_LABEL: Record<string, string> = { LEAVE_APPROVED: 'Approved leave', LEAVE_PENDING: 'Pending leave', HOLIDAY: 'Holiday', WEEKEND: 'Weekend' };

function LeaveCalendar({ leaves }: { leaves: LeaveRequest[] }) {
  const today = new Date();
  const [ym, setYm] = useState({ year: today.getFullYear(), month: today.getMonth() + 1 });
  const holidays = useAsync(() => api.get<Holiday[]>('/api/holidays', { year: ym.year }), [ym.year]);
  const cells = leaveMonthGrid(ym.year, ym.month, leaves, holidays.data ?? []);
  const todayIso = toISODate(today);
  const shift = (delta: number) => setYm(({ year, month }) => {
    const d = new Date(year, month - 1 + delta, 1);
    return { year: d.getFullYear(), month: d.getMonth() + 1 };
  });
  const taken = leaveDayCount(cells);
  return (
    <Card title="Leave calendar" actions={(
      <span className="row">
        <Button size="sm" variant="secondary" aria-label="Previous month" onClick={() => shift(-1)}>‹</Button>
        <strong style={{ minWidth: 130, textAlign: 'center' }}>{MONTHS[ym.month - 1]} {ym.year}</strong>
        <Button size="sm" variant="secondary" aria-label="Next month" onClick={() => shift(1)}>›</Button>
      </span>
    )}>
      <div className="cal compact" role="grid" aria-label={`Leave calendar for ${MONTHS[ym.month - 1]} ${ym.year}`}>
        {DOW.map((d) => <div key={d} className="dow" role="columnheader">{d}</div>)}
        {cells.map((c, i) => {
          if (!c) return <div key={`b${i}`} className="day blank" aria-hidden="true" />;
          const state = cellState(c);
          const label = c.leave ? `${titleCase(c.leave.leaveType)} (${titleCase(c.leave.status)})` : c.holiday?.name ?? STATE_LABEL[state] ?? '';
          return (
            <div key={c.iso} role="gridcell" title={label} aria-label={`${formatDate(c.iso)}${label ? `: ${label}` : ''}`}
              className={`day ${state} ${c.iso === todayIso ? 'today' : ''}`}>
              <span>{c.day}</span>
              <span className="tag">{c.leave ? (c.leave.status === 'APPROVED' ? 'LEAVE' : 'PEND') : c.holiday && !c.holiday.optional ? 'HOL' : ''}</span>
            </div>
          );
        })}
      </div>
      <div className="cal-legend small muted">
        <span><i className="swatch LEAVE_APPROVED" /> Approved</span>
        <span><i className="swatch LEAVE_PENDING" /> Pending</span>
        <span><i className="swatch HOLIDAY" /> Holiday</span>
        <span><i className="swatch WEEKEND" /> Weekend</span>
        <span>{taken} leave day{taken === 1 ? '' : 's'} this month</span>
      </div>
    </Card>
  );
}

export default function Leave() {
  const balances = useAsync(() => api.get<LeaveBalance[]>('/api/leaves/balances'));
  const history = useAsync(() => api.get<LeaveRequest[]>('/api/leaves'));
  const [open, setOpen] = useState(false);
  const { run, busy } = useAction();
  const reload = () => { void balances.reload(); void history.reload(); };
  const cancel = async (id: number) => {
    const r = await run(() => api.post(`/api/leaves/${id}/cancel`), 'Leave request cancelled');
    if (r.ok) reload();
  };

  return (
    <>
      <PageHead title="Leave" subtitle="Balances, requests and approvals."><Button onClick={() => setOpen(true)}>Apply for leave</Button></PageHead>
      <Async state={balances}>
        {(list) => (
          <div className="grid cols-4 keep2">
            {list.map((b) => (
              <Card key={b.leaveType}>
                <div className="stack sm">
                  <div className="row between"><strong>{titleCase(b.leaveType)}</strong>{b.pending > 0 && <span className="badge warn">{b.pending} pending</span>}</div>
                  <div className="stat"><span className="value">{b.available === null ? '∞' : b.available}</span><span className="hint">{b.quota === null ? `${b.used} taken this year` : `of ${b.quota} days available`}</span></div>
                  {b.quota !== null && <Progress value={b.used + b.pending} max={b.quota} />}
                </div>
              </Card>
            ))}
          </div>
        )}
      </Async>
      {history.data && <LeaveCalendar leaves={history.data} />}
      <Card title="My requests">
        <Async state={history} empty={<Empty icon="🌴" title="No leave requests yet">Use "Apply for leave" to create your first request.</Empty>}>
          {(rows) => (
            <DataTable<LeaveRequest> rows={rows} columns={[
              { key: 'type', header: 'Type', render: (r) => titleCase(r.leaveType) },
              { key: 'dates', header: 'Dates', nowrap: true, render: (r) => `${formatDate(r.startDate)}${r.endDate !== r.startDate ? ` – ${formatDate(r.endDate)}` : ''}` },
              { key: 'days', header: 'Days', align: 'right' },
              { key: 'reason', header: 'Reason' },
              { key: 'status', header: 'Status', render: (r) => (<div><StatusBadge status={r.status} />{r.reviewComment && <div className="small muted">{r.reviewComment}</div>}</div>) },
              { key: 'a', header: '', align: 'right', render: (r) => (r.status === 'PENDING' || (r.status === 'APPROVED' && r.startDate > toISODate(new Date())))
                ? <Button size="sm" variant="secondary" disabled={busy} onClick={() => cancel(r.id)}>Cancel</Button> : null },
            ]} />
          )}
        </Async>
      </Card>
      {open && balances.data && <ApplyModal balances={balances.data} onClose={() => setOpen(false)} onDone={reload} />}
    </>
  );
}
