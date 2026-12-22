import { Link } from '../lib/router';
import { useAuth } from '../lib/auth';

const FEATURES: ReadonlyArray<readonly [string, string, string]> = [
  ['🕒', 'Attendance, simplified', 'One-tap swipe in and out, live work hours and a monthly calendar that tells you where every day went.'],
  ['🌴', 'Leave you can trust', 'Real balances, working-day maths that respects holidays and weekends, and approvals that take one click.'],
  ['💸', 'Payroll without drama', 'Loss-of-pay from real attendance, PF, professional tax and TDS, reviewed before it is published.'],
  ['🧾', 'Tax declarations', 'Declare 80C, 80D and more, attach proofs, and see an estimated tax statement for the financial year.'],
  ['📨', 'Helpdesk and requests', 'IT tickets, reimbursements and letters with clear status, so nothing disappears into email.'],
  ['🎉', 'People moments', 'Announcements, kudos, posts, birthdays and work anniversaries keep a growing team connected.'],
];

export default function Landing() {
  const { user, isAdmin } = useAuth();
  const home = isAdmin ? '/admin' : '/employee';
  return (
    <div>
      <header className="landing-nav">
        <Link to="/" className="brand" style={{ padding: 0 }}><span className="brand-mark">L</span> LogSnap</Link>
        <nav className="row">
          {user ? <Link className="btn" to={home}>Open dashboard</Link> : (
            <>
              <Link className="btn ghost" to="/login">Sign in</Link>
              <Link className="btn" to="/signup">Get started</Link>
            </>
          )}
        </nav>
      </header>
      <section className="hero">
        <div>
          <span className="badge primary">HR &amp; payroll for growing teams</span>
          <h1 style={{ marginTop: 14 }}>Every people process, in one calm place.</h1>
          <p className="lead">LogSnap brings attendance, leave, payroll, tax declarations and employee engagement together, with a self-service portal your team will actually enjoy using.</p>
          <div className="row wrap">
            <Link className="btn" to={user ? home : '/signup'}>{user ? 'Go to dashboard' : 'Create your account'}</Link>
            {!user && <Link className="btn secondary" to="/login">I already have an account</Link>}
          </div>
        </div>
        <div className="hero-art" aria-hidden="true">
          <div className="card row between"><div><div className="small muted">Today</div><strong>Checked in 09:12</strong></div><span className="badge ok">Present</span></div>
          <div className="card row between"><div><div className="small muted">Casual leave</div><strong>9 of 12 days left</strong></div><span className="badge info">Balance</span></div>
          <div className="card row between"><div><div className="small muted">October payslip</div><strong>₹ 1,02,450 net pay</strong></div><span className="badge primary">Published</span></div>
        </div>
      </section>
      <section className="features" aria-label="Features">
        {FEATURES.map(([icon, title, text]) => (
          <article className="card" key={title}>
            <div style={{ fontSize: '1.6rem' }} aria-hidden="true">{icon}</div>
            <h3 style={{ margin: '8px 0 6px' }}>{title}</h3>
            <p className="muted">{text}</p>
          </article>
        ))}
      </section>
      <footer className="footer"><span>© {new Date().getFullYear()} LogSnap. Released under the MIT licence.</span><span>Built with Spring Boot, MySQL and React + TypeScript.</span></footer>
    </div>
  );
}
