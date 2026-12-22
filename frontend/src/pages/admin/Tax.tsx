import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, PageHead, StatusBadge, useAction } from '../../components/ui';
import { formatINR } from '../../lib/format';
import type { Declaration } from '../../types/api';

export default function Tax() {
  const state = useAsync(() => api.get<Declaration[]>('/api/admin/tax/declarations'));
  const { run, busy } = useAction();
  const verify = async (id: number, approved: boolean) => {
    const r = await run(() => api.post(`/api/admin/tax/declarations/${id}/verify`, { approved }), approved ? 'Declaration verified' : 'Declaration rejected');
    if (r.ok) void state.reload();
  };
  return (
    <>
      <PageHead title="Tax verification" subtitle="Declarations submitted by employees that need proof verification." />
      <Card>
        <Async state={state} empty={<Empty icon="🧾" title="No declarations awaiting verification" />}>
          {(rows) => (
            <DataTable<Declaration> rows={rows} columns={[
              { key: 'e', header: 'Employee', render: (r) => <strong>{r.employeeName}</strong> },
              { key: 'fy', header: 'FY', render: (r) => r.financialYear },
              { key: 's', header: 'Section', render: (r) => r.taxSection },
              { key: 'd', header: 'Description', render: (r) => r.description || '-' },
              { key: 'a', header: 'Amount', align: 'right', render: (r) => formatINR(r.amount) },
              { key: 'p', header: 'Proof', render: (r) => r.proofReference || <span className="muted">Not provided</span> },
              { key: 'st', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
              { key: 'x', header: '', align: 'right', render: (r) => (
                <div className="row" style={{ justifyContent: 'flex-end' }}>
                  <Button size="sm" variant="ok" disabled={busy} onClick={() => verify(r.id, true)}>Verify</Button>
                  <Button size="sm" variant="secondary" disabled={busy} onClick={() => verify(r.id, false)}>Reject</Button>
                </div>) },
            ]} />
          )}
        </Async>
      </Card>
    </>
  );
}
