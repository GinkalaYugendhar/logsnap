# Changelog

All notable changes are documented here. Format: [Keep a Changelog](https://keepachangelog.com/), versioning: [SemVer](https://semver.org/).

## [1.1.1-ts] - 2026-12-21

### Changed
- Frontend is written in **TypeScript (strict)**: typed API layer, `npm run typecheck` in CI. Same features as the JSX edition, including the leave calendar, payroll CSV export, announcement editing and the Documents page.

## [1.1.1] - 2026-12-21

### Added
- Employee **Documents** page (employment summary with print, payslip shortcuts), carried over from the TypeScript line.

## [1.1.0] - 2026-11-08

Consolidated release: the three earlier code lines (`logsnap`, `logsnap-hrms`, `logsnap1`) merged into one, moved to **MySQL**.

### Changed
- **Database: PostgreSQL → MySQL 8.** New Flyway schema (explicit foreign keys, `DATETIME(6)` UTC timestamps, `AUTO_INCREMENT`), `mysql-connector-j` + `flyway-mysql`, `mysql://` support in `DATABASE_URL`, docker-compose with MySQL 8.4, Railway instructions, H2 in MySQL mode for development and tests. `ddl-auto` now defaults to `none` (set `JPA_DDL_AUTO=validate` to verify).
- Enum columns are pinned to `VARCHAR`; refresh tokens are compared case-sensitively in Java (MySQL collations are case-insensitive).
- Maven wrapper (`./mvnw`) added.

### Added
- **Announcements** (from `logsnap-hrms`): HR publishes, pins, edits and deletes company news; shown on the employee home page and under Engage.
- **Leave calendar** on the Leave page (approved/pending leave, holidays, weekends).
- **Payroll CSV export** (from `logsnap`) with spreadsheet-formula-injection protection.
- Tests: `DatabaseUrlTest`, `AnnouncementIntegrationTest`, `SchemaMappingTest`, opt-in `MySqlCompatibilityIT` (CI job against a real MySQL), frontend tests for CSV, calendar and announcement rules.

### Fixed
- Unsupported HTTP methods / content types answered 500; they now answer 405 / 415 / 406.

### Migration note
The schema is new for MySQL; existing PostgreSQL data must be migrated (see `docs/DATABASE.md`).

## [1.0.0] - 2026-11-06

### Added
- Employee portal: attendance swipe and calendar, leave with balances, payslips and YTD, tax declarations and statement, service requests, engagement feed and kudos, holidays, directory, profile.
- HR console: dashboard analytics, employee and department management, attendance view, leave approvals, payroll run and publish, request handling, tax verification, holiday management.
- JWT authentication with rotating refresh tokens, lockout, role-based access.
- Flyway schema, sample data seeder, OpenAPI docs, Actuator health.
- New React 19 + Vite client with responsive layout and dark mode.
- Docker image, docker compose, Railway config, GitHub Actions CI.
- Unit and integration tests; documentation; MIT licence.

### Known limitations
- Payroll and tax are estimates; no file uploads; in-memory login lockout; no notifications.
