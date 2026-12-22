import { useState } from 'react';
import type { FormEvent } from 'react';
import { api, fieldErrorsOf } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, Input, Modal, PageHead, Select, Stat, StatusBadge, useAction } from '../../components/ui';
import type { FormChange } from '../../components/ui';
import { formatINR } from '../../lib/format';
import { fyOptions } from './Salary';
import type { Declaration, DeclarationRequest, FieldErrors, TaxSection, TaxStatement } from '../../types/api';

export const SECTIONS: ReadonlyArray<{ value: TaxSection; label: string }> = [
  { value: '80C', label: '80C · PF, PPF, ELSS, life insurance (max ₹1.5L)' },
  { value: '80D', label: '80D · Health insurance' },
  { value: '80CCD', label: '80CCD · NPS' },
  { value: '24B', label: '24(b) · Home loan interest' },
  { value: 'HRA', label: 'HRA · House rent' },
  { value: 'LTA', label: 'LTA · Leave travel allowance' },
  { value: 'FBP', label: 'FBP · Flexible benefit plan' },
  { value: 'OTHER', label: 'Other' },
];

interface DeclarationForm {
  taxSection: TaxSection;
  description: string;
  amount: string;
}

function DeclarationModal({ fy, initial, onClose, onDone }: { fy: string; initial: Declaration | null; onClose: () => void; onDone: () => void }) {
  const [f, setF] = useState<DeclarationForm>(initial
    ? { taxSection: initial.taxSection, description: initial.description ?? '', amount: String(initial.amount) }
    : { taxSection: '80C', description: '', amount: '' });
  const [errors, setErrors] = useState<FieldErrors>({});
  const { run, busy } = useAction();
  const set = (k: keyof DeclarationForm) => (e: FormChange) => setF((s) => ({ ...s, [k]: e.target.value }));
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!(Number(f.amount) > 0)) { setErrors({ amount: 'Enter an amount greater than zero' }); return; }
    const body: DeclarationRequest = { financialYear: fy, taxSection: f.taxSection, description: f.description, amount: Number(f.amount) };
    const r = await run(() => (initial ? api.put(`/api/tax/declarations/${initial.id}`, body) : api.post('/api/tax/declarations', body)), 'Declaration saved');
    if (r.ok) { onDone(); onClose(); } else setErrors(fieldErrorsOf(r.error));
  };
  return (
    <Modal title={initial ? 'Edit declaration' : 'New declaration'} onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="decl-form" loading={busy}>Save</Button></>}>
      <form id="decl-form" className="form-grid" onSubmit={submit} noValidate>
        <Select id="section" full label="Section" value={f.taxSection} onChange={set('taxSection')} options={SECTIONS} />
        <Input id="desc" full label="Description" maxLength={200} value={f.description} onChange={set('description')} error={errors.description} />
        <Input id="amount" full label="Amount (₹)" type="number" min="1" step="1" value={f.amount} onChange={set('amount')} error={errors.amount} />
      </form>
    </Modal>
  );
}

function ProofModal({ item, onClose, onDone }: { item: Declaration; onClose: () => void; onDone: () => void }) {
  const [ref, setRef] = useState(item.proofReference ?? '');
  const { run, busy } = useAction();
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!ref.trim()) return;
    const r = await run(() => api.put(`/api/tax/declarations/${item.id}/proof`, { proofReference: ref.trim() }), 'Proof reference saved');
    if (r.ok) { onDone(); onClose(); }
  };
  return (
    <Modal title="Proof of investment" onClose={onClose} footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="proof-form" loading={busy}>Save</Button></>}>
      <form id="proof-form" onSubmit={submit}>
        <Input id="proof" label="Policy / receipt / certificate number" maxLength={200} value={ref} onChange={(e) => setRef(e.target.value)} />
      </form>
    </Modal>
  );
}

export default function Tax() {
  const [fy, setFy] = useState(fyOptions()[0]);
  const list = useAsync(() => api.get<Declaration[]>('/api/tax/declarations', { fy }), [fy]);
  const statement = useAsync(() => api.get<TaxStatement>('/api/tax/statement', { fy }), [fy]);
  // `null` = closed, `'new'` = creating, otherwise editing that declaration
  const [editing, setEditing] = useState<Declaration | 'new' | null>(null);
  const [proof, setProof] = useState<Declaration | null>(null);
  const { run, busy } = useAction();
  const reload = () => { void list.reload(); void statement.reload(); };
  const remove = async (id: number) => {
    const r = await run(() => api.del(`/api/tax/declarations/${id}`), 'Declaration removed');
    if (r.ok) reload();
  };
  const submit = async () => {
    const r = await run(() => api.post(`/api/tax/declarations/submit?fy=${encodeURIComponent(fy)}`), 'Declarations submitted for verification');
    if (r.ok) reload();
  };

  return (
    <>
      <PageHead title="Tax declarations" subtitle="Declare investments and see your estimated tax.">
        <div style={{ minWidth: 150 }}><Select id="fy" aria-label="Financial year" value={fy} onChange={(e) => setFy(e.target.value)} options={fyOptions().map((v) => ({ value: v, label: `FY ${v}` }))} /></div>
        <Button onClick={() => setEditing('new')}>Add declaration</Button>
      </PageHead>
      <Async state={statement}>
        {(s) => (
          <>
            <div className="grid cols-4 keep2">
              <Card><Stat label="Annual CTC" value={formatINR(s.annualCtc)} /></Card>
              <Card><Stat label="Taxable income" value={formatINR(s.taxableIncome)} hint={s.regime} /></Card>
              <Card><Stat label="Estimated annual tax" value={formatINR(s.estimatedAnnualTax)} /></Card>
              <Card><Stat label="TDS paid so far" value={formatINR(s.tdsYtd)} hint={`Balance ${formatINR(s.balanceTax)}`} /></Card>
            </div>
            {s.notes?.length > 0 && <div className="alert info stack sm">{s.notes.map((n) => <span key={n}>{n}</span>)}</div>}
          </>
        )}
      </Async>
      <Card title="My declarations" actions={<Button size="sm" variant="secondary" loading={busy} onClick={submit}>Submit drafts for verification</Button>}>
        <Async state={list} empty={<Empty icon="🧾" title="No declarations for this year">Add your investments to reduce your taxable income.</Empty>}>
          {(rows) => (
            <DataTable<Declaration> rows={rows} columns={[
              { key: 's', header: 'Section', render: (r) => <strong>{r.taxSection}</strong> },
              { key: 'd', header: 'Description', render: (r) => r.description || '-' },
              { key: 'amt', header: 'Amount', align: 'right', render: (r) => formatINR(r.amount) },
              { key: 'p', header: 'Proof', render: (r) => r.proofReference || '-' },
              { key: 'st', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
              { key: 'a', header: '', align: 'right', render: (r) => (
                <div className="row" style={{ justifyContent: 'flex-end' }}>
                  {r.status === 'DRAFT' && <Button size="sm" variant="secondary" onClick={() => setEditing(r)}>Edit</Button>}
                  {r.status !== 'VERIFIED' && <Button size="sm" variant="secondary" onClick={() => setProof(r)}>Proof</Button>}
                  {r.status === 'DRAFT' && <Button size="sm" variant="ghost" disabled={busy} onClick={() => remove(r.id)}>Delete</Button>}
                </div>) },
            ]} />
          )}
        </Async>
      </Card>
      {editing && <DeclarationModal fy={fy} initial={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onDone={reload} />}
      {proof && <ProofModal item={proof} onClose={() => setProof(null)} onDone={reload} />}
    </>
  );
}
