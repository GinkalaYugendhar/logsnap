import { useState } from 'react';
import type { FormEvent } from 'react';
import { api, fieldErrorsOf } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Input, Modal, PageHead, useAction } from '../../components/ui';
import { formatDate, toISODate } from '../../lib/format';
import type { FieldErrors, Holiday, HolidayRequest } from '../../types/api';

function HolidayModal({ year, onClose, onDone }: { year: number; onClose: () => void; onDone: () => void }) {
  const [f, setF] = useState<HolidayRequest>({ name: '', date: toISODate(new Date(year, 0, 1)), optional: false });
  const [errors, setErrors] = useState<FieldErrors>({});
  const { run, busy } = useAction();
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!f.name.trim()) { setErrors({ name: 'A name is required' }); return; }
    const r = await run(() => api.post('/api/admin/holidays', f), 'Holiday added');
    if (r.ok) { onDone(); onClose(); } else setErrors(fieldErrorsOf(r.error));
  };
  return (
    <Modal title="Add holiday" onClose={onClose} footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="hol-form" loading={busy}>Add</Button></>}>
      <form id="hol-form" className="stack" onSubmit={submit} noValidate>
        <Input id="name" label="Name" maxLength={120} value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} error={errors.name} />
        <Input id="date" label="Date" type="date" value={f.date} onChange={(e) => setF({ ...f, date: e.target.value })} error={errors.date} />
        <label className="row"><input type="checkbox" checked={f.optional} onChange={(e) => setF({ ...f, optional: e.target.checked })} /> Optional holiday (working day for payroll)</label>
      </form>
    </Modal>
  );
}

export default function Holidays() {
  const [year, setYear] = useState(new Date().getFullYear());
  const state = useAsync(() => api.get<Holiday[]>('/api/holidays', { year }), [year]);
  const [open, setOpen] = useState(false);
  const { run, busy } = useAction();
  const remove = async (h: Holiday) => {
    if (!window.confirm(`Remove ${h.name}?`)) return;
    const r = await run(() => api.del(`/api/admin/holidays/${h.id}`), 'Holiday removed');
    if (r.ok) void state.reload();
  };
  return (
    <>
      <PageHead title="Holidays" subtitle="Company holiday calendar.">
        <Button variant="secondary" size="sm" aria-label="Previous year" onClick={() => setYear(year - 1)}>‹</Button><strong>{year}</strong>
        <Button variant="secondary" size="sm" aria-label="Next year" onClick={() => setYear(year + 1)}>›</Button>
        <Button onClick={() => setOpen(true)}>Add holiday</Button>
      </PageHead>
      <Card>
        <Async state={state} empty={<Empty icon="📅" title={`No holidays defined for ${year}`} />}>
          {(rows) => (
            <DataTable<Holiday> rows={rows} columns={[
              { key: 'd', header: 'Date', nowrap: true, render: (r) => formatDate(r.date) },
              { key: 'w', header: 'Day', render: (r) => r.dayOfWeek },
              { key: 'n', header: 'Holiday', render: (r) => <strong>{r.name}</strong> },
              { key: 't', header: 'Type', render: (r) => <span className={`badge ${r.optional ? 'warn' : 'primary'}`}>{r.optional ? 'Optional' : 'Company holiday'}</span> },
              { key: 'a', header: '', align: 'right', render: (r) => <Button size="sm" variant="ghost" disabled={busy} onClick={() => remove(r)}>Remove</Button> },
            ]} />
          )}
        </Async>
      </Card>
      {open && <HolidayModal year={year} onClose={() => setOpen(false)} onDone={() => void state.reload()} />}
    </>
  );
}
