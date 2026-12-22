import { useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { Link, isActive, useRouter } from '../lib/router';
import { useAuth, useCurrentUser } from '../lib/auth';
import { Avatar } from './ui';

export type Area = 'admin' | 'employee';

export interface NavItem {
  to: string;
  label: string;
  icon: string;
  exact?: boolean;
}

export const EMPLOYEE_NAV: NavItem[] = [
  { to: '/employee', label: 'Home', icon: '🏠', exact: true },
  { to: '/employee/attendance', label: 'Attendance', icon: '🕒' },
  { to: '/employee/leave', label: 'Leave', icon: '🌴' },
  { to: '/employee/salary', label: 'Salary', icon: '💸' },
  { to: '/employee/tax', label: 'Tax declarations', icon: '🧾' },
  { to: '/employee/requests', label: 'Requests', icon: '📨' },
  { to: '/employee/documents', label: 'Documents', icon: '📄' },
  { to: '/employee/engage', label: 'Engage', icon: '🎉' },
  { to: '/employee/holidays', label: 'Holidays', icon: '📅' },
  { to: '/employee/directory', label: 'Directory', icon: '👥' },
  { to: '/employee/profile', label: 'My profile', icon: '🙍' },
];

export const ADMIN_NAV: NavItem[] = [
  { to: '/admin', label: 'Dashboard', icon: '📊', exact: true },
  { to: '/admin/employees', label: 'Employees', icon: '👥' },
  { to: '/admin/departments', label: 'Departments', icon: '🏢' },
  { to: '/admin/attendance', label: 'Attendance', icon: '🕒' },
  { to: '/admin/leaves', label: 'Leave approvals', icon: '🌴' },
  { to: '/admin/payroll', label: 'Payroll', icon: '💸' },
  { to: '/admin/requests', label: 'Service requests', icon: '📨' },
  { to: '/admin/tax', label: 'Tax verification', icon: '🧾' },
  { to: '/admin/announcements', label: 'Announcements', icon: '📣' },
  { to: '/admin/holidays', label: 'Holidays', icon: '📅' },
];

function useTheme() {
  const [theme, setTheme] = useState<string>(() => {
    try { return localStorage.getItem('logsnap.theme') || ''; } catch { return ''; }
  });
  useEffect(() => {
    if (theme) document.documentElement.setAttribute('data-theme', theme);
    else document.documentElement.removeAttribute('data-theme');
    try { localStorage.setItem('logsnap.theme', theme); } catch { /* ignore */ }
  }, [theme]);
  const dark = theme === 'dark' || (!theme && Boolean(window.matchMedia?.('(prefers-color-scheme: dark)').matches));
  return { dark, toggle: () => setTheme(dark ? 'light' : 'dark') };
}

export default function Shell({ area, children }: { area: Area; children: ReactNode }) {
  const user = useCurrentUser();
  const { isAdmin, logout } = useAuth();
  const { path, navigate } = useRouter();
  const [open, setOpen] = useState(false);
  const theme = useTheme();
  const nav = area === 'admin' ? ADMIN_NAV : EMPLOYEE_NAV;

  useEffect(() => setOpen(false), [path]);

  const signOut = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="shell">
      <aside className={`sidebar ${open ? 'open' : ''}`} aria-label="Primary">
        <Link to={area === 'admin' ? '/admin' : '/employee'} className="brand">
          <span className="brand-mark">L</span> LogSnap
        </Link>
        <nav className="nav">
          <div className="nav-section">{area === 'admin' ? 'HR console' : 'Self service'}</div>
          {nav.map((n) => (
            <Link key={n.to} to={n.to} aria-current={isActive(path, n.to, n.exact) ? 'page' : undefined}>
              <span className="ico" aria-hidden="true">{n.icon}</span>{n.label}
            </Link>
          ))}
          {isAdmin && (
            <>
              <div className="nav-section">Switch view</div>
              <Link to={area === 'admin' ? '/employee' : '/admin'}>
                <span className="ico" aria-hidden="true">🔁</span>{area === 'admin' ? 'Employee portal' : 'HR console'}
              </Link>
            </>
          )}
        </nav>
        <button className="btn secondary block" type="button" onClick={signOut}>Sign out</button>
      </aside>
      <div className={`scrim ${open ? 'open' : ''}`} onClick={() => setOpen(false)} aria-hidden="true" />
      <div className="main">
        <header className="topbar">
          <button className="icon-btn menu-btn" type="button" aria-label="Open menu" aria-expanded={open} onClick={() => setOpen(true)}>☰</button>
          <div className="grow" />
          <button className="icon-btn" type="button" onClick={theme.toggle} aria-label="Toggle dark mode" title="Toggle dark mode">
            {theme.dark ? '☀️' : '🌙'}
          </button>
          <Link to="/employee/profile" className="row" style={{ color: 'inherit' }}>
            <Avatar name={`${user.firstName} ${user.lastName}`} />
            <span className="small" style={{ lineHeight: 1.2 }}>
              <strong>{user.firstName} {user.lastName}</strong><br />
              <span className="muted">{user.designation || user.role}</span>
            </span>
          </Link>
        </header>
        <main className="content" id="main">{children}</main>
      </div>
    </div>
  );
}
