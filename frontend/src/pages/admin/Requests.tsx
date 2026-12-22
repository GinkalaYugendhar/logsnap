import { useState } from 'react';
import type { FormEvent } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Modal, PageHead, Select, StatusBadge, Textarea, useAction } from '../../components/ui';
import { formatDateTime, formatINR, titleCase } from '../../lib/format';
import type { RequestStatus, RequestType, ServiceRequest, ServiceRequestUpdate } from '../../types/api';

const STATUSES: ReadonlyArray<RequestStatus> = ['OPEN', 'IN_PROGRESS', 'APPROVED', 'REJECTED', 'CLOSED'];
const TYPES: ReadonlyArray<RequestType> = ['HELPDESK', 'REIMBURSEMENT', 'DOCUMENT', 'FEEDBACK'];

function RespondModal({ item, onClose, onDone }: { item: ServiceRequest; onClose: () => void; onDone: () => void }) {
  const [f, setF] = useState<ServiceRequestUpdate>({ status: item.status === 'OPEN' ? 'IN_PROGRESS' : item.status, response: item.response ?? '' });
  const { run, busy } = useAction();
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const r = await run(() => api.put(`/api/admin/requests/${item.id}`, f), 'Request updated');
    if (r.ok) { onDone(); onClose(); }
  };
  return (
    <Modal title="Update request" onClose={onClose} footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="respond-form" loading={busy}>Save</Button></>}>
      <p><strong>{item.subject}</strong><br /><span className="muted">{item.employeeName} · {titleCase(item.type)}</span></p>
      {item.description && <p className="muted">{item.description}</p>}
      <form id="respond-form" className="stack" onSubmit={submit}>
        <Select id="status" label="Status" value={f.status} onChange={(e) => setF({ ...f, status: e.target.value as RequestStatus })} options={STATUSES} />
        <Textarea id="response" label="Response to employee" maxLength={1000} value={f.response} onChange={(e) => setF({ ...f, response: e.target.value })} />
      </form>
    </Modal>
  );
}

export default function Requests() {
  const [status, setStatus] = useState('');
  const [type, setType] = useState('');
  const state = useAsync(() => api.get<ServiceRequest[]>('/api/admin/requests', { status, type }), [status, type]);
  const [item, setItem] = useState<ServiceRequest | null>(null);
  return (
    <>
      <PageHead title="Service requests" subtitle="Helpdesk tickets, reimbursements and document requests.">
        <Select id="type" aria-label="Type" value={type} onChange={(e) => setType(e.target.value)} placeholder="All types" options={TYPES} />
        <Select id="status" aria-label="Status" value={status} onChange={(e) => setStatus(e.target.value)} placeholder="Any status" options={STATUSES} />
      </PageHead>
      <Card>
        <Async state={state} empty={<Empty icon="📨" title="No requests match" />}>
          {(rows) => (
            <DataTable<ServiceRequest> rows={rows} columns={[
              { key: 's', header: 'Request', render: (r) => (<div><strong>{r.subject}</strong><div className="small muted">{r.employeeName} · {titleCase(r.type)}{r.category ? ` · ${r.category}` : ''}</div></div>) },
              { key: 'a', header: 'Amount', align: 'right', render: (r) => (r.amount ? formatINR(r.amount, { precise: true }) : '-') },
              { key: 'st', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
              { key: 'c', header: 'Raised', nowrap: true, render: (r) => formatDateTime(r.createdAt) },
              { key: 'x', header: '', align: 'right', render: (r) => <Button size="sm" variant="secondary" onClick={() => setItem(r)}>Respond</Button> },
            ]} />
          )}
        </Async>
      </Card>
      {item && <RespondModal item={item} onClose={() => setItem(null)} onDone={() => void state.reload()} />}
    </>
  );
}
