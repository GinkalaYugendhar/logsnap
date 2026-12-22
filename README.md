# LogSnap

HR, attendance, leave and payroll in one place: a self-service portal for employees and a console for HR admins.

[![CI](https://github.com/OWNER/logsnap/actions/workflows/ci.yml/badge.svg)](.github/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-blue) ![Spring Boot 3.3](https://img.shields.io/badge/Spring%20Boot-3.3-brightgreen) ![React 19](https://img.shields.io/badge/React-19-61dafb) ![MySQL 8](https://img.shields.io/badge/MySQL-8-4479a1) ![License: MIT](https://img.shields.io/badge/license-MIT-yellow)

> Replace `OWNER` in the badge URL with your GitHub account or organisation.

<p align="center">
  <img src="docs/screenshots/employee-home.png" alt="Employee home with announcements" width="62%">
  <img src="docs/screenshots/mobile-home.png" alt="Mobile layout" width="19%">
</p>
<p align="center">
  <img src="docs/screenshots/leave-calendar.png" alt="Leave calendar" width="40%">
  <img src="docs/screenshots/admin-dashboard.png" alt="HR dashboard" width="40%">
</p>

> The screenshots are real captures of the web client running against fixture data.

## Features

**Employee portal**
- **Attendance:** one-tap swipe in/out with a live clock, monthly calendar (present, half day, absent, leave, holiday, weekend) and daily log.
- **Leave:** casual, sick, earned and unpaid leave with real balances, working-day maths that skips weekends and company holidays, overlap detection, cancellation and approval comments, plus a **month calendar** showing approved leave, pending leave, holidays and weekends.
- **Salary:** published payslips (printable / save as PDF) and year-to-date report by Indian financial year.
- **Tax:** section-wise declarations (80C, 80D, 80CCD, 24(b), HRA, LTA, FBP), proof references, submit for verification, and an estimated tax statement.
- **Requests:** helpdesk tickets, reimbursements, document requests and feedback with status and responses.
- **Engage:** team feed with likes, kudos with badges, birthdays and work anniversaries.
- **Announcements:** company news from HR on the home page and in Engage, with pinned items first.
- Holiday calendar, people directory, profile, dark mode, fully responsive layout.

**HR admin console**
- Dashboard with attendance trend, payroll trend, headcount by department and leave mix.
- Employee and department management (search, filter, paging, deactivate).
- Daily attendance view, leave approvals, service-request handling, tax-proof verification, holiday calendar.
- **Payroll:** process a month from real attendance (loss of pay), review, then publish. Unpublished runs can be discarded and re-run. Payslips of a run can be **exported to CSV** (spreadsheet-formula safe).
- **Announcements:** publish, pin, edit and delete company-wide notices.

**Platform**
- JWT access tokens plus rotating refresh tokens, BCrypt passwords, account lockout, role-based access, uniform JSON errors.
- Flyway-managed MySQL schema, OpenAPI docs, health endpoint, Docker image, CI pipeline (including a job against a real MySQL).

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.3 (Web, Security, Data JPA, Validation, Actuator), Flyway, springdoc-openapi, jjwt |
| Database | MySQL 8 (production), H2 in MySQL mode (zero-setup development and unit/integration tests) |
| Frontend | React 19, TypeScript (strict), Vite 6 (runtime dependencies are only `react` and `react-dom`) |
| Tests | JUnit 5, Mockito, AssertJ, Spring MockMvc; Vitest + jsdom |
| Delivery | Multi-stage Docker build, docker compose, GitHub Actions, Railway config |

## Quick start

### Option 1: Docker (MySQL + app on port 8080)

```bash
cp .env.example .env            # then set JWT_SECRET (openssl rand -base64 48)
SEED_DATA=true docker compose up --build
```

Open <http://localhost:8080> (the first start takes a little longer while MySQL initialises). `SEED_DATA=true` loads fictional sample data; see [Demo accounts](#demo-accounts).
For a real deployment leave `SEED_DATA=false` and set `ADMIN_EMAIL` / `ADMIN_PASSWORD` to create the first administrator.

### Option 2: Local development (hot reload)

Requirements: JDK 21 (Maven is bundled through `./mvnw`), Node 20+. No database needed: the `dev` profile uses a file-based H2 database in MySQL mode and runs the very same Flyway migrations as production.

```bash
# terminal 1: API on :8080 (H2 file database in ./data, sample data loaded)
./mvnw spring-boot:run

# terminal 2: web client on :5173 (proxies /api to :8080)
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. Swagger UI is at <http://localhost:8080/swagger-ui.html>.

### Option 3: Against a real MySQL

```bash
docker compose up -d db                       # MySQL 8 on 127.0.0.1:3306 (database/user/password: logsnap)
export SPRING_PROFILES_ACTIVE=prod JWT_SECRET="$(openssl rand -base64 48)" \
  SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/logsnap?connectionTimeZone=UTC&allowPublicKeyRetrieval=true&useSSL=false' \
  SPRING_DATASOURCE_USERNAME=logsnap SPRING_DATASOURCE_PASSWORD=logsnap SEED_DATA=true ADMIN_SIGNUP_CODE=LOGSNAP-ADMIN
./mvnw spring-boot:run
```

Flyway creates all tables on first start. `allowPublicKeyRetrieval=true&useSSL=false` is for a local, unencrypted connection only; use TLS for any remote database.

### Demo accounts

Only when sample data is loaded (`dev` profile or `SEED_DATA=true`):

| Role | Email | Password |
|---|---|---|
| HR admin | `admin@logsnap.com` | `Admin@123` |
| Employee | `priya.sharma@logsnap.com` (and the other seeded people, `first.last@logsnap.com`) | `Employee@123` |

In the `dev` profile the admin sign-up code is `LOGSNAP-ADMIN`. **Never use demo credentials outside local development.**

## Configuration

All settings are environment variables; see [`.env.example`](.env.example).

| Variable | Default | Description |
|---|---|---|
| `JWT_SECRET` | dev only | **Required in production**, 32+ characters. The `prod` profile refuses to start without it. |
| `DATABASE_URL` | none | `mysql://user:pass@host:3306/db` (Railway style; percent-encode special characters in the password). Alternatively `SPRING_DATASOURCE_URL/USERNAME/PASSWORD`. Only read in the `prod` profile. |
| `JPA_DDL_AUTO` | `none` | Set to `validate` to make Hibernate verify the entities against the schema at start-up. CI does this on a real MySQL. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | empty | Creates the first admin on startup if no admin exists. |
| `ADMIN_SIGNUP_CODE` | empty | Enables admin registration on `/signup` with this code. Empty disables it. |
| `CORS_ORIGINS` | localhost origins | Comma-separated origins; only needed if the client is hosted separately. |
| `SEED_DATA` | `true` in dev, else `false` | Load sample data when the database is empty. |
| `APP_TIMEZONE` | `Asia/Kolkata` | Time zone for "today", attendance and payroll cut-offs. |
| `JWT_ACCESS_MINUTES`, `JWT_REFRESH_DAYS` | 30, 7 | Token lifetimes. |
| `PORT` | 8080 | HTTP port. |

## Project layout

```
.
├── pom.xml, mvnw                Maven build (Java 21) and wrapper
├── Dockerfile, docker-compose.yml, railway.toml
├── src/main/java/com/gy/logsnap
│   ├── config/                  Security, CORS, typed properties, seeder, DB URL adapter, OpenAPI
│   ├── controller/              REST controllers (auth, employee, attendance, leave, salary, tax, requests, engage, announcements, admin)
│   ├── service/                 Business rules (payroll calculator, leave, attendance, tax, ...)
│   ├── repository/              Spring Data JPA repositories
│   ├── entity/                  JPA entities and enums
│   ├── dto/, mapper/            API contracts and mapping
│   ├── security/                JWT filter/service, principal, login lockout
│   └── exception/               Typed exceptions and the global error handler
├── src/main/resources
│   ├── db/migration/            Flyway SQL migrations (MySQL dialect; also run on H2 in MySQL mode)
│   └── data/dummy-data.json     Fictional sample data
├── src/test/java                Unit and integration tests
├── frontend/                    React client (built into the jar by the Docker build)
└── docs/                        Architecture, API, database, deployment, testing
```

> The earlier `src/main/webapp/logsnap` Create React App client is replaced by `frontend/`.

## Testing

```bash
./mvnw verify                    # backend unit + integration tests (H2), JaCoCo report in target/site/jacoco
cd frontend && npm test          # frontend unit tests
cd frontend && npm run lint && npm run build

# against a real MySQL (what the CI "mysql" job does; the database must be empty)
MYSQL_TEST_URL='jdbc:mysql://localhost:3306/logsnap_test?connectionTimeZone=UTC&allowPublicKeyRetrieval=true&useSSL=false' \
MYSQL_TEST_USER=root MYSQL_TEST_PASSWORD=secret ./mvnw test -Dtest=MySqlCompatibilityIT
```

See [docs/TESTING.md](docs/TESTING.md).

## Documentation

- [Architecture](docs/ARCHITECTURE.md): components, request flow, key business rules
- [API reference](docs/API.md): every endpoint with roles
- [Database](docs/DATABASE.md): ER diagram and table notes
- [Deployment](docs/DEPLOYMENT.md): Docker, Railway, MySQL, hardening checklist
- [Testing](docs/TESTING.md)
- [Contributing](CONTRIBUTING.md), [Security policy](SECURITY.md), [Code of conduct](CODE_OF_CONDUCT.md), [Changelog](CHANGELOG.md)

## Scope and limitations

- **Payroll and tax figures are estimates.** The calculator implements a simplified salary structure and the new-regime slabs documented in `PayrollCalculator`. Have a qualified professional validate it against your policies and current law before paying real salaries.
- Proofs of investment are stored as reference numbers; file upload is not implemented.
- Login lockout is held in memory, so it is per instance. Use a shared store for multi-instance deployments.
- No email or push notifications yet.
- Commit `frontend/package-lock.json` after your first `npm install` (it could not be generated offline); until then the Docker build uses `npm install`.
- Moving from the previous PostgreSQL-based version needs a data migration (the schema is new); see [docs/DATABASE.md](docs/DATABASE.md#moving-from-postgresql).

## Licence

[MIT](LICENSE). Third-party components are listed in [NOTICE.md](NOTICE.md).
