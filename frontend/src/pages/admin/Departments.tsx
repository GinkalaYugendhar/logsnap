import { useState } from 'react';
import type { FormEvent } from 'react';
import { api, fieldErrorsOf } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Input, Modal, PageHead, useAction } from '../../components/ui';
import type { Department, DepartmentRequest, FieldErrors } from '../../types/api';

function DepartmentModal({ initial, onClose, onDone }: { initial: Department | null; onClose: () => void; onDone: () => void }) {
  const [f, setF] = useState<DepartmentRequest>({ name: initial?.name ?? '', description: initial?.description ?? '' });
  const [errors, setErrors] = useState<FieldErrors>({});
  const { run, busy } = useAction();
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!f.name.trim()) { setErrors({ name: 'A name is required' }); return; }
    const r = await run(() => (initial ? api.put(`/api/admin/departments/${initial.id}`, f) : api.post('/api/admin/departments', f)), 'Department saved');
    if (r.ok) { onDone(); onClose(); } else setErrors(fieldErrorsOf(r.error));
  };
  return (
    <Modal title={initial ? 'Edit department' : 'New department'} onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="dept-form" loading={busy}>Save</Button></>}>
      <form id="dept-form" className="stack" onSubmit={submit} noValidate>
        <Input id="name" label="Name" maxLength={100} value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} error={errors.name} />
        <Input id="desc" label="Description" maxLength={255} value={f.description} onChange={(e) => setF({ ...f, description: e.target.value })} error={errors.description} />
      </form>
    </Modal>
  );
}

export default function Departments() {
  const state = useAsync(() => api.get<Department[]>('/api/admin/departments'));
  const [editing, setEditing] = useState<Department | 'new' | null>(null);
  const { run, busy } = useAction();
  const remove = async (d: Department) => {
    if (!window.confirm(`Delete the ${d.name} department?`)) return;
    const r = await run(() => api.del(`/api/admin/departments/${d.id}`), 'Department deleted');
    if (r.ok) void state.reload();
  };
  return (
    <>
      <PageHead title="Departments" subtitle="Organise your teams."><Button onClick={() => setEditing('new')}>New department</Button></PageHead>
      <Card>
        <Async state={state} empty={<Empty icon="🏢" title="No departments yet" />}>
          {(rows) => (
            <DataTable<Department> rows={rows} columns={[
              { key: 'n', header: 'Department', render: (r) => <strong>{r.name}</strong> },
              { key: 'd', header: 'Description', render: (r) => r.description || '-' },
              { key: 'h', header: 'Headcount', align: 'right', render: (r) => r.headcount },
              { key: 'a', header: '', align: 'right', render: (r) => (
                <div className="row" style={{ justifyContent: 'flex-end' }}>
                  <Button size="sm" variant="secondary" onClick={() => setEditing(r)}>Edit</Button>
                  <Button size="sm" variant="ghost" disabled={busy || r.headcount > 0} title={r.headcount > 0 ? 'Move employees out first' : ''} onClick={() => remove(r)}>Delete</Button>
                </div>) },
            ]} />
          )}
        </Async>
      </Card>
      {editing && <DepartmentModal initial={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onDone={() => void state.reload()} />}
    </>
  );
}
