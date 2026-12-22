# Security Policy

## Reporting a vulnerability

Please **do not** open a public issue. Report privately through GitHub's
"Report a vulnerability" (Security tab) on this repository, or email the maintainers at the
address listed in the repository profile. Include steps to reproduce, affected version and impact.

We aim to acknowledge reports within 3 business days and to provide a fix or mitigation plan within 30 days.

## Supported versions

Only the latest release receives security fixes.

## Built-in protections

- BCrypt password hashing; passwords are never logged or returned.
- Short-lived JWT access tokens and rotating, revocable refresh tokens.
- Account lockout after repeated failed logins.
- Role-based authorisation on the server; employees can only access their own data.
- Input validation on every request body; uniform error responses that do not leak internals.
- The `prod` profile refuses to start without `JWT_SECRET`; demo data and the admin sign-up code are off by default.

## Operator responsibilities

Use TLS, keep secrets in a secret manager, restrict CORS, back up the database and review the
[production checklist](docs/DEPLOYMENT.md#production-checklist). Never use demo credentials outside local development.
Rotate `JWT_SECRET` if it may have leaked (all sessions are then invalidated).
