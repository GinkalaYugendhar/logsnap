import { useState } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Modal, PageHead, StatusBadge, Tabs, Textarea, useAction } from '../../components/ui';
import { formatDate, titleCase } from '../../lib/format';
import type { LeaveRequest } from '../../types/api';

type Outcome = 'approve' | 'reject';

function ReviewModal({ leave, outcome, onClose, onDone }: { leave: LeaveRequest; outcome: Outcome; onClose: () => void; onDone: () => void }) {
  const [comment, setComment] = useState('');
  const { run, busy } = useAction();
  const approve = outcome === 'approve';
  const submit = async () => {
    const r = await run(() => api.post(`/api/admin/leaves/${leave.id}/${outcome}`, { comment }), approve ? 'Leave approved' : 'Leave rejected');
    if (r.ok) { onDone(); onClose(); }
  };
  return (
    <Modal title={`${approve ? 'Approve' : 'Reject'} leave`} onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button variant={approve ? 'ok' : 'danger'} loading={busy} onClick={submit}>{approve ? 'Approve' : 'Reject'}</Button></>}>
      <p><strong>{leave.employeeName}</strong> · {titleCase(leave.leaveType)} · {leave.days} day(s)<br /><span className="muted">{formatDate(leave.startDate)} – {formatDate(leave.endDate)}</span></p>
      <p className="muted">“{leave.reason}”</p>
      <Textarea id="comment" label="Comment (optional)" maxLength={500} value={comment} onChange={(e) => setComment(e.target.value)} />
    </Modal>
  );
}

type StatusTab = 'PENDING' | 'APPROVED' | 'REJECTED' | 'ALL';

export default function Leaves() {
  const [status, setStatus] = useState<StatusTab>('PENDING');
  const state = useAsync(() => api.get<LeaveRequest[]>('/api/admin/leaves', { status: status === 'ALL' ? undefined : status }), [status]);
  const [review, setReview] = useState<{ leave: LeaveRequest; outcome: Outcome } | null>(null);
  return (
    <>
      <PageHead title="Leave approvals" subtitle="Review requests from your team.">
        <Tabs<StatusTab> value={status} onChange={setStatus} tabs={[{ value: 'PENDING', label: 'Pending' }, { value: 'APPROVED', label: 'Approved' }, { value: 'REJECTED', label: 'Rejected' }, { value: 'ALL', label: 'All' }]} />
      </PageHead>
      <Card>
        <Async state={state} empty={<Empty icon="✅" title="Nothing to review" />}>
          {(rows) => (
            <DataTable<LeaveRequest> rows={rows} columns={[
              { key: 'e', header: 'Employee', render: (r) => (<div><strong>{r.employeeName}</strong><div className="small muted">{r.employeeCode}</div></div>) },
              { key: 't', header: 'Type', render: (r) => titleCase(r.leaveType) },
              { key: 'd', header: 'Dates', nowrap: true, render: (r) => `${formatDate(r.startDate)}${r.endDate !== r.startDate ? ` – ${formatDate(r.endDate)}` : ''}` },
              { key: 'n', header: 'Days', align: 'right', render: (r) => r.days },
              { key: 'r', header: 'Reason', render: (r) => r.reason },
              { key: 's', header: 'Status', render: (r) => (<div><StatusBadge status={r.status} />{r.reviewedBy && <div className="small muted">by {r.reviewedBy}</div>}</div>) },
              { key: 'a', header: '', align: 'right', render: (r) => r.status === 'PENDING' ? (
                <div className="row" style={{ justifyContent: 'flex-end' }}>
                  <Button size="sm" variant="ok" onClick={() => setReview({ leave: r, outcome: 'approve' })}>Approve</Button>
                  <Button size="sm" variant="secondary" onClick={() => setReview({ leave: r, outcome: 'reject' })}>Reject</Button>
                </div>) : null },
            ]} />
          )}
        </Async>
      </Card>
      {review && <ReviewModal {...review} onClose={() => setReview(null)} onDone={() => void state.reload()} />}
    </>
  );
}
