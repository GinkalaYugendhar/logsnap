import { useState } from 'react';
import type { FormEvent } from 'react';
import { api, fieldErrorsOf } from '../../lib/api';
import { useAuth, useCurrentUser } from '../../lib/auth';
import { Avatar, Button, Card, Input, PageHead, Select, useAction } from '../../components/ui';
import type { FormChange } from '../../components/ui';
import { formatDate, formatINR } from '../../lib/format';
import type { Employee, FieldErrors } from '../../types/api';

function Detail({ label, value }: { label: string; value?: string | null }) {
  return <div><div className="small muted">{label}</div><strong>{value || '-'}</strong></div>;
}

interface ProfileForm {
  phone: string;
  location: string;
  gender: string;
  dateOfBirth: string;
}

export default function Profile() {
  const user = useCurrentUser();
  const { setUser, isAdmin } = useAuth();
  const [f, setF] = useState<ProfileForm>({ phone: user.phone ?? '', location: user.location ?? '', gender: user.gender ?? '', dateOfBirth: user.dateOfBirth ?? '' });
  const [errors, setErrors] = useState<FieldErrors>({});
  const { run, busy } = useAction();
  const set = (k: keyof ProfileForm) => (e: FormChange) => setF((s) => ({ ...s, [k]: e.target.value }));
  const save = async (e: FormEvent) => {
    e.preventDefault();
    const body = { phone: f.phone, location: f.location, gender: f.gender, dateOfBirth: f.dateOfBirth || null };
    const r = await run(() => api.put<Employee>('/api/employee/me', body), 'Profile updated');
    if (r.ok) { setUser(r.result); setErrors({}); } else setErrors(fieldErrorsOf(r.error));
  };
  return (
    <>
      <PageHead title="My profile" subtitle="Your employment details and contact information." />
      <div className="grid split">
        <Card title="Contact details">
          <form className="form-grid" onSubmit={save} noValidate>
            <Input id="phone" label="Phone" type="tel" value={f.phone} onChange={set('phone')} error={errors.phone} />
            <Input id="location" label="Location" value={f.location} onChange={set('location')} error={errors.location} />
            <Select id="gender" label="Gender" value={f.gender} onChange={set('gender')} placeholder="Prefer not to say" options={['Female', 'Male', 'Non-binary']} />
            <Input id="dob" label="Date of birth" type="date" value={f.dateOfBirth} onChange={set('dateOfBirth')} error={errors.dateOfBirth} />
            <div className="full"><Button type="submit" loading={busy}>Save changes</Button></div>
          </form>
        </Card>
        <Card title="Employment">
          <div className="row" style={{ marginBottom: 14 }}><Avatar size="lg" name={`${user.firstName} ${user.lastName}`} />
            <div><h2>{user.firstName} {user.lastName}</h2><span className="badge primary">{isAdmin ? 'HR administrator' : 'Employee'}</span></div></div>
          <div className="stack sm">
            <Detail label="Employee code" value={user.employeeCode} /><Detail label="Email" value={user.email} />
            <Detail label="Designation" value={user.designation} /><Detail label="Department" value={user.department} />
            <Detail label="Reporting manager" value={user.managerName} /><Detail label="Date of joining" value={formatDate(user.dateOfJoining)} />
            <Detail label="Annual CTC" value={formatINR(user.annualCtc)} />
          </div>
        </Card>
      </div>
    </>
  );
}
