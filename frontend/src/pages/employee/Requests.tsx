import { useState } from 'react';
import type { FormEvent } from 'react';
import { api, fieldErrorsOf } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Input, Modal, PageHead, Select, StatusBadge, Tabs, Textarea, useAction } from '../../components/ui';
import type { FormChange } from '../../components/ui';
import { formatDateTime, formatINR, titleCase } from '../../lib/format';
import type { FieldErrors, RequestType, ServiceRequest, ServiceRequestCreate } from '../../types/api';

export interface RequestTypeMeta {
  value: RequestType;
  label: string;
  cats: string[];
}

export const REQUEST_TYPES: ReadonlyArray<RequestTypeMeta> = [
  { value: 'HELPDESK', label: 'Helpdesk', cats: ['IT', 'HR', 'Payroll', 'Facilities', 'Other'] },
  { value: 'REIMBURSEMENT', label: 'Reimbursement', cats: ['Travel', 'Medical', 'Food', 'Internet', 'Other'] },
  { value: 'DOCUMENT', label: 'Documents', cats: ['Employment letter', 'Salary certificate', 'Experience letter', 'Other'] },
  { value: 'FEEDBACK', label: 'Feedback', cats: ['Suggestion', 'Appreciation', 'Concern'] },
];

interface NewRequestForm {
  category: string;
  subject: string;
  description: string;
  amount: string;
}

function NewRequest({ type, onClose, onDone }: { type: RequestType; onClose: () => void; onDone: () => void }) {
  const meta = REQUEST_TYPES.find((t) => t.value === type) ?? REQUEST_TYPES[0];
  const [f, setF] = useState<NewRequestForm>({ category: meta.cats[0], subject: '', description: '', amount: '' });
  const [errors, setErrors] = useState<FieldErrors>({});
  const { run, busy } = useAction();
  const set = (k: keyof NewRequestForm) => (e: FormChange) => setF((s) => ({ ...s, [k]: e.target.value }));
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const v: FieldErrors = {};
    if (!f.subject.trim()) v.subject = 'A subject is required';
    if (type === 'REIMBURSEMENT' && !(Number(f.amount) > 0)) v.amount = 'Enter the claim amount';
    setErrors(v);
    if (Object.keys(v).length) return;
    const body: ServiceRequestCreate = {
      type,
      category: f.category,
      subject: f.subject.trim(),
      description: f.description.trim() || undefined,
      amount: type === 'REIMBURSEMENT' ? Number(f.amount) : undefined,
    };
    const r = await run(() => api.post('/api/requests', body), 'Request submitted');
    if (r.ok) { onDone(); onClose(); } else setErrors(fieldErrorsOf(r.error));
  };
  return (
    <Modal title={`New ${meta.label.toLowerCase()} request`} onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="req-form" loading={busy}>Submit</Button></>}>
      <form id="req-form" className="form-grid" onSubmit={submit} noValidate>
        <Select id="cat" label="Category" value={f.category} onChange={set('category')} options={meta.cats.map((c) => ({ value: c, label: c }))} />
        {type === 'REIMBURSEMENT' && <Input id="amount" label="Amount (₹)" type="number" min="1" step="0.01" value={f.amount} onChange={set('amount')} error={errors.amount} />}
        <Input id="subject" full label="Subject" maxLength={200} value={f.subject} onChange={set('subject')} error={errors.subject} />
        <Textarea id="description" full label="Details" maxLength={2000} value={f.description} onChange={set('description')} error={errors.description} />
      </form>
    </Modal>
  );
}

export default function Requests() {
  const [type, setType] = useState<RequestType>('HELPDESK');
  const state = useAsync(() => api.get<ServiceRequest[]>('/api/requests', { type }), [type]);
  const [open, setOpen] = useState(false);
  return (
    <>
      <PageHead title="Requests" subtitle="Raise tickets, claim expenses and request documents.">
        <Button onClick={() => setOpen(true)}>New request</Button>
      </PageHead>
      <Tabs<RequestType> value={type} onChange={setType} tabs={REQUEST_TYPES.map(({ value, label }) => ({ value, label }))} />
      <Card>
        <Async state={state} empty={<Empty icon="📨" title="No requests in this category" />}>
          {(rows) => (
            <DataTable<ServiceRequest> rows={rows} columns={[
              { key: 'subject', header: 'Subject', render: (r) => (<div><strong>{r.subject}</strong><div className="small muted">{titleCase(r.category || '')}{r.description ? ` · ${r.description}` : ''}</div></div>) },
              ...(type === 'REIMBURSEMENT' ? [{ key: 'amount', header: 'Amount', align: 'right' as const, render: (r: ServiceRequest) => formatINR(r.amount, { precise: true }) }] : []),
              { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
              { key: 'response', header: 'Response', render: (r) => r.response || <span className="muted">Awaiting response</span> },
              { key: 'created', header: 'Raised', nowrap: true, render: (r) => formatDateTime(r.createdAt) },
            ]} />
          )}
        </Async>
      </Card>
      {open && <NewRequest type={type} onClose={() => setOpen(false)} onDone={() => void state.reload()} />}
    </>
  );
}
