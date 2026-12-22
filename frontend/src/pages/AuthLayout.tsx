import type { ReactNode } from 'react';
import { Link } from '../lib/router';

export default function AuthLayout({
  title, subtitle, children, footer,
}: { title: string; subtitle?: string; children: ReactNode; footer?: ReactNode }) {
  return (
    <div className="auth">
      <aside className="auth-hero">
        <Link to="/" className="brand" style={{ color: '#fff', padding: 0 }}>
          <span className="brand-mark" style={{ background: 'rgba(255,255,255,.2)' }}>L</span> LogSnap
        </Link>
        <div className="stack">
          <h1 style={{ fontSize: '2.1rem', letterSpacing: '-.02em' }}>Run people operations without the paperwork.</h1>
          <ul>
            <li><span aria-hidden="true">✅</span>Swipe in and out, and see hours add up live</li>
            <li><span aria-hidden="true">✅</span>Apply for leave with accurate balances</li>
            <li><span aria-hidden="true">✅</span>Payslips, tax statements and requests in one place</li>
          </ul>
        </div>
        <p className="small" style={{ opacity: 0.85 }}>Secure by design: short-lived tokens, rotating refresh tokens and account lockout.</p>
      </aside>
      <div className="auth-form-wrap">
        <div className="auth-card">
          <div><h1>{title}</h1>{subtitle && <p className="muted">{subtitle}</p>}</div>
          {children}
          {footer && <p className="small muted">{footer}</p>}
        </div>
      </div>
    </div>
  );
}
