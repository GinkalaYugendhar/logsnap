# Architecture

## Overview

```mermaid
flowchart LR
    Browser["React SPA<br/>(employee portal + HR console)"] -->|"HTTPS JSON + Bearer JWT"| API
    subgraph Spring Boot
      API["Controllers"] --> SVC["Services<br/>(business rules)"]
      SVC --> REPO["Spring Data repositories"]
      SEC["JwtAuthFilter + SecurityConfig"] -.-> API
    end
    REPO --> DB[("MySQL 8<br/>schema by Flyway")]
    Browser -. "static files" .-> API
```

In production the React build is embedded in the jar (`classpath:/static`) and `SpaController` forwards
client-side routes (`/login`, `/employee/**`, `/admin/**`) to `index.html`, so one container serves both.
In development Vite serves the client and proxies `/api` to Spring Boot.

## Backend layers

| Layer | Responsibility |
|---|---|
| `controller` | HTTP mapping, validation (`@Valid`), resolving the signed-in user. No business logic. |
| `service` | Business rules and transactions. Maps entities to DTOs inside the transaction (lazy associations). |
| `repository` | Queries. Fetch graphs are declared per query to avoid N+1 problems. |
| `entity` | JPA model; the schema itself is owned by Flyway. Entities are checked against it by `SchemaMappingTest` (every build) and by `MySqlCompatibilityIT` with `ddl-auto=validate` on a real MySQL (CI); set `JPA_DDL_AUTO=validate` to enforce the same at start-up. |
| `security` | JWT creation/validation, principal, login lockout. |
| `exception` | Typed exceptions mapped by `GlobalExceptionHandler` to one error shape. |

A single `Clock` bean (zone from `app.timezone`) is the only time source for business rules, which keeps
attendance and payroll logic deterministic and testable.

## Authentication and authorisation

1. `POST /api/auth/login` verifies credentials (BCrypt) and returns a 30 minute access JWT and a 7 day opaque refresh token.
2. Every `/api/**` call carries `Authorization: Bearer <access token>`; `JwtAuthFilter` loads the user and rejects disabled accounts.
3. When the access token expires the client calls `POST /api/auth/refresh`. The presented refresh token is revoked and a new pair is issued (rotation), so a stolen token that was already used cannot be replayed.
4. `/api/admin/**` requires `ROLE_ADMIN`; all other `/api/**` routes require authentication. Employees can only read their own records because services resolve the employee from the token, never from request parameters.
5. Five consecutive failed logins lock the email for 15 minutes.

Error body for every failure:

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed", "path": "/api/leaves", "fieldErrors": { "reason": "must not be blank" } }
```

## Key business rules

| Area | Rule |
|---|---|
| Attendance | One record per employee per day. Swipe-out under 4 hours (240 min) marks a half day. Days with no record are *absent* unless weekend, holiday or approved leave. |
| Leave | Days = Mon-Fri excluding non-optional holidays. Quotas per calendar year: casual 12, sick 12, earned 15, unpaid unlimited. Pending and approved requests both count against the balance. No overlapping requests, no spanning two calendar years, not older than 30 days, not more than a year ahead, not before joining. Admins cannot review their own requests. |
| Payroll | Monthly gross = CTC / 12; basic 50%; HRA 40% of basic; special allowance is the remainder. Employee PF 12% of basic capped at 1,800. Professional tax 200 above 15,000 gross. TDS is a monthly estimate under the new regime (75,000 standard deduction, 87A rebate to 12 lakh with marginal relief, 4% cess). Loss of pay = gross x LOP days / days in month, where LOP counts absences, half days (0.5), approved unpaid leave and days before joining. |
| Payroll lifecycle | `PROCESSED` (admin only) -> `PUBLISHED` (visible to employees). One run per month; unpublished runs can be deleted and re-run; published runs are immutable. |
| Tax | Indian financial year (April-March). Drafts can be edited and deleted; submitted declarations await admin verification. |

## Frontend

- `lib/api.js`: fetch wrapper with bearer token, single-flight token refresh and `ApiError`.
- `lib/router.tsx`: small History API router (the route table is fixed and known).
- `lib/auth.tsx`: session bootstrap, login, signup and logout.
- `components/`: design-system primitives (cards, forms, modals, toasts, tables) and dependency-free SVG charts.
- `pages/employee`, `pages/admin`: one file per screen. Layout is mobile-first with a drawer navigation under 900 px and light/dark themes.

## Announcements

`AnnouncementController` serves `GET /api/announcements` to every signed-in user and the write operations under
`/api/admin/announcements` (ADMIN only, enforced by the `/api/admin/**` rule in `SecurityConfig`). `AnnouncementService`
sorts pinned items first (then newest), records the author's display name at publish time, and `DashboardService` includes
the latest three in the employee dashboard so the home page needs no extra request. The UI shows them on Home and in
Engage → Announcements; HR manages them at `/admin/announcements`.

## Client-side helpers worth knowing

| Module | Role |
|---|---|
| `lib/csv.js` | RFC 4180 CSV writer. Cells beginning with `= + - @` are prefixed with `'` so a spreadsheet never executes them (CSV injection); negative numbers stay numeric. Used for the payroll export. |
| `lib/calendar.js` | Month grid for the leave calendar. Weekends and company holidays are not shown as leave (matching the server's working-day rule); approved wins over pending; rejected/cancelled are ignored. |
