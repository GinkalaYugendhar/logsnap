# API reference

Base path `/api`. All endpoints return JSON. Except where noted, send `Authorization: Bearer <accessToken>`.
Interactive documentation: `/swagger-ui.html` (OpenAPI JSON at `/v3/api-docs`).

**Roles:** *Public* needs no token, *User* is any signed-in account, *Admin* requires the `ADMIN` role.

## Authentication

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/auth/signup` | Public | Register. Body: `firstName, lastName, email, password, phone?, role?, adminCode?`. `role=ADMIN` needs the configured sign-up code. Returns 201 with tokens. |
| POST | `/auth/login` | Public | Body: `email, password`. Returns `accessToken, refreshToken, tokenType, expiresIn, user`. 401 on bad credentials, 429 when locked. |
| POST | `/auth/refresh` | Public | Body: `refreshToken`. Rotates the pair. |
| POST | `/auth/logout` | Public | Body: `refreshToken`. Revokes it. |
| GET | `/auth/me` | User | Current employee profile. |

## Employee self-service

| Method | Path | Description |
|---|---|---|
| GET | `/employee/me` | Profile. |
| PUT | `/employee/me` | Update `phone, location, gender, dateOfBirth`. |
| GET | `/employee/dashboard` | Home screen data: today's attendance, leave balances, latest payslip, holidays, counts, celebrations and the latest three announcements. |
| GET | `/employee/directory` | Active colleagues (id, name, code, designation, department). |
| POST | `/attendance/check-in`, `/attendance/check-out` | Swipe. 409 if already done today. |
| GET | `/attendance/today` | Today's state and server time. |
| GET | `/attendance?year&month` | Monthly summary with per-day entries. |
| POST | `/leaves` | Apply: `leaveType, startDate, endDate, reason`. 201. |
| GET | `/leaves` | My requests. |
| GET | `/leaves/balances?year` | Quota, used, pending, available per type. |
| POST | `/leaves/{id}/cancel` | Cancel a pending (or future approved) request. |
| GET | `/salary/payslips` | Published payslips. |
| GET | `/salary/payslips/{id}` | One payslip (own only). |
| GET | `/salary/ytd?fy=2026-27` | Year-to-date report. |
| GET/POST | `/tax/declarations` | List (`?fy`) / create (`financialYear, taxSection, description, amount`). |
| PUT/DELETE | `/tax/declarations/{id}` | Edit / delete a draft. |
| POST | `/tax/declarations/submit?fy=` | Submit drafts for verification. |
| PUT | `/tax/declarations/{id}/proof` | Set `proofReference`. |
| GET | `/tax/statement?fy=` | Estimated tax statement. |
| GET/POST | `/requests` | List (`?type`) / create (`type, category, subject, description, amount?`). Types: `HELPDESK, REIMBURSEMENT, DOCUMENT, FEEDBACK`. |
| GET | `/holidays?year`, `/holidays/upcoming` | Holiday calendar. |
| GET | `/announcements` | Company announcements, pinned first then newest. |
| GET/POST | `/engage/posts` | Paged feed (`page,size`) / create post. |
| POST | `/engage/posts/{id}/like` | Toggle like. |
| GET/POST | `/engage/kudos` | Recent kudos / send (`toEmployeeId, badge, message`). |
| GET | `/engage/kudos/summary` | Received and given counts. |

## HR administration (Admin)

| Method | Path | Description |
|---|---|---|
| GET | `/admin/stats` | Dashboard metrics and chart series. |
| GET | `/admin/employees?q&departmentId&active&page&size` | Search employees (paged). |
| GET/POST | `/admin/employees`, `/admin/employees/{id}` | Read / create. |
| PUT | `/admin/employees/{id}` | Update (optional new password revokes sessions). |
| DELETE | `/admin/employees/{id}` | Deactivate (cannot deactivate yourself). |
| GET/POST/PUT/DELETE | `/admin/departments[/{id}]` | Manage departments (delete only when empty). |
| GET | `/admin/attendance?date=YYYY-MM-DD` | Everyone's attendance for a day. |
| GET | `/admin/leaves?status` | Leave requests. |
| POST | `/admin/leaves/{id}/approve`, `/reject` | Optional body `{ "comment": "..." }`. |
| GET | `/admin/payroll` | Payroll runs. |
| POST | `/admin/payroll/run` | `{ month, year }` creates a `PROCESSED` run. |
| GET | `/admin/payroll/{id}/slips` | Slips in a run. |
| POST | `/admin/payroll/{id}/publish` | Make slips visible to employees. |
| DELETE | `/admin/payroll/{id}` | Discard an unpublished run. |
| GET | `/admin/requests?status&type` | Service requests. |
| PUT | `/admin/requests/{id}` | `{ status, response }`. |
| GET | `/admin/tax/declarations` | Declarations awaiting verification. |
| POST | `/admin/tax/declarations/{id}/verify` | `{ "approved": true|false }`. |
| POST/DELETE | `/admin/holidays[/{id}]` | Manage holidays. |
| POST | `/admin/announcements` | `{ title (≤150), body (≤2000), pinned }` → `201`; the author name is taken from the signed-in profile. |
| PUT/DELETE | `/admin/announcements/{id}` | Edit / delete (`404` for an unknown id). |

## Status codes

`200` ok, `201` created, `400` validation / business rule, `401` missing or expired token, `403` not allowed or account disabled,
`404` not found, `405` method not allowed, `409` conflict (duplicate, overlap, already done), `415` unsupported content type, `429` account locked, `500` unexpected (details are logged, never returned).
