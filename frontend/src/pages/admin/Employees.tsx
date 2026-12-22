import { useState } from 'react';
import type { FormEvent } from 'react';
import { api, fieldErrorsOf } from '../../lib/api';
import { useAsync, useDebounced } from '../../lib/hooks';
import { Async, Avatar, Button, Card, DataTable, Empty, Input, Modal, PageHead, Select, StatusBadge, useAction } from '../../components/ui';
import type { FormChange } from '../../components/ui';
import { formatDate, formatINR, toISODate } from '../../lib/format';
import type { Department, DirectoryEntry, Employee, EmployeeRequest, FieldErrors, PageResponse, Role } from '../../types/api';

/** Form state keeps every field as text so inputs stay controlled; toPayload converts it for the API. */
export interface EmployeeForm {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  phone: string;
  designation: string;
  departmentId: string;
  managerId: string;
  dateOfJoining: string;
  dateOfBirth: string;
  gender: string;
  location: string;
  annualCtc: string;
  role: Role;
  active: boolean;
}

const BLANK: EmployeeForm = {
  firstName: '', lastName: '', email: '', password: '', phone: '', designation: '', departmentId: '', managerId: '',
  dateOfJoining: toISODate(new Date()), dateOfBirth: '', gender: '', location: '', annualCtc: '', role: 'EMPLOYEE', active: true,
};

export function validateEmployee(f: EmployeeForm, isNew: boolean): FieldErrors {
  const e: FieldErrors = {};
  if (!f.firstName.trim()) e.firstName = 'Required';
  if (!f.lastName.trim()) e.lastName = 'Required';
  if (!/^\S+@\S+\.\S+$/.test(f.email)) e.email = 'Enter a valid email';
  if (isNew && f.password.length < 8) e.password = 'At least 8 characters';
  if (!isNew && f.password && f.password.length < 8) e.password = 'At least 8 characters';
  if (!f.dateOfJoining) e.dateOfJoining = 'Required';
  if (f.annualCtc === '' || Number(f.annualCtc) < 0) e.annualCtc = 'Enter the annual CTC (0 or more)';
  return e;
}

export function toPayload(f: EmployeeForm): EmployeeRequest {
  return {
    firstName: f.firstName,
    lastName: f.lastName,
    email: f.email,
    phone: f.phone,
    designation: f.designation,
    gender: f.gender,
    location: f.location,
    role: f.role,
    active: f.active,
    dateOfJoining: f.dateOfJoining,
    departmentId: f.departmentId ? Number(f.departmentId) : null,
    managerId: f.managerId ? Number(f.managerId) : null,
    annualCtc: Number(f.annualCtc),
    dateOfBirth: f.dateOfBirth || null,
    password: f.password || undefined,
  };
}

function toForm(e: Employee): EmployeeForm {
  return {
    firstName: e.firstName, lastName: e.lastName, email: e.email, password: '', phone: e.phone ?? '', designation: e.designation ?? '',
    departmentId: e.departmentId === null ? '' : String(e.departmentId), managerId: e.managerId === null ? '' : String(e.managerId),
    dateOfJoining: e.dateOfJoining, dateOfBirth: e.dateOfBirth ?? '', gender: e.gender ?? '', location: e.location ?? '',
    annualCtc: String(e.annualCtc), role: e.role, active: e.active,
  };
}

interface ModalProps {
  initial: Employee | null;
  departments: Department[];
  people: DirectoryEntry[];
  onClose: () => void;
  onDone: () => void;
}

function EmployeeModal({ initial, departments, people, onClose, onDone }: ModalProps) {
  const isNew = !initial;
  const [f, setF] = useState<EmployeeForm>(initial ? toForm(initial) : BLANK);
  const [errors, setErrors] = useState<FieldErrors>({});
  const { run, busy } = useAction();
  const set = (k: keyof EmployeeForm) => (e: FormChange) =>
    setF((s) => ({ ...s, [k]: e.target.type === 'checkbox' ? (e.target as HTMLInputElement).checked : e.target.value }));
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const v = validateEmployee(f, isNew);
    setErrors(v);
    if (Object.keys(v).length) return;
    const body = toPayload(f);
    const r = await run(() => (initial ? api.put(`/api/admin/employees/${initial.id}`, body) : api.post('/api/admin/employees', body)),
      isNew ? 'Employee created' : 'Employee updated');
    if (r.ok) { onDone(); onClose(); } else setErrors(fieldErrorsOf(r.error));
  };
  return (
    <Modal title={initial ? `Edit ${initial.firstName}` : 'Add employee'} onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="emp-form" loading={busy}>Save</Button></>}>
      <form id="emp-form" className="form-grid" onSubmit={submit} noValidate>
        <Input id="fn" label="First name" value={f.firstName} onChange={set('firstName')} error={errors.firstName} />
        <Input id="ln" label="Last name" value={f.lastName} onChange={set('lastName')} error={errors.lastName} />
        <Input id="em" label="Work email" type="email" value={f.email} onChange={set('email')} error={errors.email} />
        <Input id="pw" label={isNew ? 'Initial password' : 'New password (optional)'} type="password" autoComplete="new-password" value={f.password} onChange={set('password')} error={errors.password} />
        <Input id="ph" label="Phone" value={f.phone} onChange={set('phone')} error={errors.phone} />
        <Input id="ds" label="Designation" value={f.designation} onChange={set('designation')} error={errors.designation} />
        <Select id="dp" label="Department" value={f.departmentId} onChange={set('departmentId')} placeholder="None" options={departments.map((d) => ({ value: d.id, label: d.name }))} />
        <Select id="mg" label="Reporting manager" value={f.managerId} onChange={set('managerId')} placeholder="None"
          options={people.filter((p) => p.id !== initial?.id).map((p) => ({ value: p.id, label: p.name }))} />
        <Input id="dj" label="Date of joining" type="date" value={f.dateOfJoining} onChange={set('dateOfJoining')} error={errors.dateOfJoining} />
        <Input id="db" label="Date of birth" type="date" value={f.dateOfBirth} onChange={set('dateOfBirth')} error={errors.dateOfBirth} />
        <Select id="gn" label="Gender" value={f.gender} onChange={set('gender')} placeholder="Not specified" options={['Female', 'Male', 'Non-binary']} />
        <Input id="lc" label="Location" value={f.location} onChange={set('location')} error={errors.location} />
        <Input id="ct" label="Annual CTC (₹)" type="number" min="0" value={f.annualCtc} onChange={set('annualCtc')} error={errors.annualCtc} />
        <Select id="rl" label="Access role" value={f.role} onChange={set('role')} options={['EMPLOYEE', 'ADMIN']} />
        {!isNew && <label className="row full"><input type="checkbox" checked={f.active} onChange={set('active')} /> Account is active</label>}
      </form>
    </Modal>
  );
}

export default function Employees() {
  const [q, setQ] = useState('');
  const [departmentId, setDepartmentId] = useState('');
  const [active, setActive] = useState('');
  const [page, setPage] = useState(0);
  const dq = useDebounced(q);
  const list = useAsync(() => api.get<PageResponse<Employee>>('/api/admin/employees', { q: dq, departmentId, active, page, size: 10 }), [dq, departmentId, active, page]);
  const depts = useAsync(() => api.get<Department[]>('/api/admin/departments'));
  const people = useAsync(() => api.get<DirectoryEntry[]>('/api/employee/directory'));
  // `null` = closed, `'new'` = creating, otherwise editing that employee
  const [editing, setEditing] = useState<Employee | 'new' | null>(null);
  const { run, busy } = useAction();

  const deactivate = async (e: Employee) => {
    if (!window.confirm(`Deactivate ${e.firstName} ${e.lastName}? They will no longer be able to sign in.`)) return;
    const r = await run(() => api.del(`/api/admin/employees/${e.id}`), 'Employee deactivated');
    if (r.ok) void list.reload();
  };

  return (
    <>
      <PageHead title="Employees" subtitle="Manage the people in your organisation."><Button onClick={() => setEditing('new')}>Add employee</Button></PageHead>
      <Card>
        <div className="grid cols-3" style={{ marginBottom: 14 }}>
          <Input id="search" aria-label="Search employees" placeholder="Search name, code or email" value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} />
          <Select id="dept" aria-label="Department" value={departmentId} onChange={(e) => { setDepartmentId(e.target.value); setPage(0); }} placeholder="All departments"
            options={(depts.data ?? []).map((d) => ({ value: d.id, label: d.name }))} />
          <Select id="active" aria-label="Status" value={active} onChange={(e) => { setActive(e.target.value); setPage(0); }} placeholder="Any status"
            options={[{ value: 'true', label: 'Active' }, { value: 'false', label: 'Inactive' }]} />
        </div>
        <Async state={list}>
          {(res) => (
            <>
              <DataTable<Employee> rows={res.content} empty={<Empty icon="🔎" title="No employees match your filters" />} columns={[
                { key: 'n', header: 'Employee', render: (r) => (<div className="row"><Avatar name={`${r.firstName} ${r.lastName}`} /><div><strong>{r.firstName} {r.lastName}</strong><div className="small muted">{r.email}</div></div></div>) },
                { key: 'c', header: 'Code', render: (r) => r.employeeCode },
                { key: 'd', header: 'Role / department', render: (r) => (<div>{r.designation || '-'}<div className="small muted">{r.department || 'Unassigned'}</div></div>) },
                { key: 'j', header: 'Joined', nowrap: true, render: (r) => formatDate(r.dateOfJoining) },
                { key: 'ctc', header: 'CTC', align: 'right', render: (r) => formatINR(r.annualCtc) },
                { key: 's', header: 'Status', render: (r) => <StatusBadge status={r.active ? 'ACTIVE' : 'INACTIVE'} /> },
                { key: 'a', header: '', align: 'right', render: (r) => (
                  <div className="row" style={{ justifyContent: 'flex-end' }}>
                    <Button size="sm" variant="secondary" onClick={() => setEditing(r)}>Edit</Button>
                    {r.active && <Button size="sm" variant="ghost" disabled={busy} onClick={() => deactivate(r)}>Deactivate</Button>}
                  </div>) },
              ]} />
              <div className="row between" style={{ marginTop: 14 }}>
                <span className="small muted">{res.totalElements} employee{res.totalElements === 1 ? '' : 's'}</span>
                <div className="row">
                  <Button size="sm" variant="secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
                  <span className="small muted">Page {res.page + 1} of {Math.max(res.totalPages, 1)}</span>
                  <Button size="sm" variant="secondary" disabled={page + 1 >= res.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
                </div>
              </div>
            </>
          )}
        </Async>
      </Card>
      {editing && <EmployeeModal initial={editing === 'new' ? null : editing} departments={depts.data ?? []} people={people.data ?? []}
        onClose={() => setEditing(null)} onDone={() => { void list.reload(); void people.reload(); }} />}
    </>
  );
}
