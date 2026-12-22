import { useState } from 'react';
import type { ChangeEvent, FormEvent } from 'react';
import { useAuth } from '../lib/auth';
import { errorMessage } from '../lib/api';
import { Link, useRouter } from '../lib/router';
import { Button, Input } from '../components/ui';
import AuthLayout from './AuthLayout';

const SHOW_DEMO = import.meta.env.DEV || import.meta.env.VITE_DEMO_HINT === 'true';
const DEMOS: ReadonlyArray<readonly [string, string, string]> = [
  ['Admin', 'admin@logsnap.com', 'Admin@123'],
  ['Employee', 'priya.sharma@logsnap.com', 'Employee@123'],
];

interface LoginForm {
  email: string;
  password: string;
}

export default function Login() {
  const { login } = useAuth();
  const { navigate } = useRouter();
  const [form, setForm] = useState<LoginForm>({ email: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k: keyof LoginForm) => (e: ChangeEvent<HTMLInputElement>) => setForm((f) => ({ ...f, [k]: e.target.value }));

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const user = await login(form.email.trim(), form.password);
      navigate(user.role === 'ADMIN' ? '/admin' : '/employee', { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthLayout title="Welcome back" subtitle="Sign in to your LogSnap workspace."
      footer={<>New to LogSnap? <Link to="/signup">Create an account</Link></>}>
      <form className="stack" onSubmit={submit} noValidate>
        {error && <div className="alert bad" role="alert">{error}</div>}
        <Input id="email" label="Work email" type="email" autoComplete="username" required value={form.email} onChange={set('email')} />
        <Input id="password" label="Password" type="password" autoComplete="current-password" required value={form.password} onChange={set('password')} />
        <Button type="submit" loading={busy} disabled={!form.email || !form.password}>Sign in</Button>
      </form>
      {SHOW_DEMO && (
        <div className="alert info stack sm">
          <strong>Demo accounts</strong>
          <div className="row wrap">
            {DEMOS.map(([label, email, password]) => (
              <Button key={label} size="sm" variant="secondary" onClick={() => setForm({ email, password })}>{label}</Button>
            ))}
          </div>
        </div>
      )}
    </AuthLayout>
  );
}
