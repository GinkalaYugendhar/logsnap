import { useState } from 'react';
import type { ChangeEvent, FormEvent } from 'react';
import { useAuth } from '../lib/auth';
import { errorMessage, fieldErrorsOf } from '../lib/api';
import { Link, useRouter } from '../lib/router';
import { Button, Input, Tabs } from '../components/ui';
import AuthLayout from './AuthLayout';
import type { FieldErrors, Role } from '../types/api';

const PASSWORD_RULE = /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/;

export interface SignupForm {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  phone: string;
  role: Role;
  adminCode: string;
}

export function validateSignup(f: SignupForm): FieldErrors {
  const errors: FieldErrors = {};
  if (!f.firstName.trim()) errors.firstName = 'First name is required';
  if (!f.lastName.trim()) errors.lastName = 'Last name is required';
  if (!/^\S+@\S+\.\S+$/.test(f.email)) errors.email = 'Enter a valid email address';
  if (!PASSWORD_RULE.test(f.password)) errors.password = 'Use 8+ characters with at least one letter and one number';
  if (f.role === 'ADMIN' && !f.adminCode.trim()) errors.adminCode = 'The admin access code is required';
  return errors;
}

export default function Signup() {
  const { signup } = useAuth();
  const { navigate } = useRouter();
  const [form, setForm] = useState<SignupForm>({ firstName: '', lastName: '', email: '', password: '', phone: '', role: 'EMPLOYEE', adminCode: '' });
  const [errors, setErrors] = useState<FieldErrors>({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k: keyof SignupForm) => (e: ChangeEvent<HTMLInputElement>) => setForm((f) => ({ ...f, [k]: e.target.value }));

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError('');
    const v = validateSignup(form);
    setErrors(v);
    if (Object.keys(v).length) return;
    setBusy(true);
    try {
      const user = await signup({ ...form, email: form.email.trim(), adminCode: form.role === 'ADMIN' ? form.adminCode : undefined });
      navigate(user.role === 'ADMIN' ? '/admin' : '/employee', { replace: true });
    } catch (err) {
      setErrors(fieldErrorsOf(err));
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthLayout title="Create your account" subtitle="It takes less than a minute."
      footer={<>Already registered? <Link to="/login">Sign in</Link></>}>
      <form className="stack" onSubmit={submit} noValidate>
        <Tabs<Role> value={form.role} onChange={(role) => setForm((f) => ({ ...f, role }))}
          tabs={[{ value: 'EMPLOYEE', label: 'Employee' }, { value: 'ADMIN', label: 'HR admin' }]} />
        {error && <div className="alert bad" role="alert">{error}</div>}
        <div className="form-grid">
          <Input id="firstName" label="First name" value={form.firstName} onChange={set('firstName')} error={errors.firstName} autoComplete="given-name" />
          <Input id="lastName" label="Last name" value={form.lastName} onChange={set('lastName')} error={errors.lastName} autoComplete="family-name" />
          <Input id="email" full label="Work email" type="email" value={form.email} onChange={set('email')} error={errors.email} autoComplete="email" />
          <Input id="password" full label="Password" type="password" value={form.password} onChange={set('password')} error={errors.password} autoComplete="new-password" />
          <Input id="phone" full label="Phone (optional)" type="tel" value={form.phone} onChange={set('phone')} error={errors.phone} autoComplete="tel" />
          {form.role === 'ADMIN' && (
            <Input id="adminCode" full label="Admin access code" type="password" value={form.adminCode} onChange={set('adminCode')} error={errors.adminCode} />
          )}
        </div>
        <Button type="submit" loading={busy}>Create account</Button>
      </form>
    </AuthLayout>
  );
}
