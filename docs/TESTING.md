# Testing

## Backend (`./mvnw verify`)

| Test | Type | Covers |
|---|---|---|
| `PayrollCalculatorTest` | unit | Salary structure, PF cap, professional tax, LOP, slabs, 87A rebate, marginal relief, monotonic tax |
| `HolidayServiceTest` | unit (Mockito) | Weekend detection, working-day counting, optional vs company holidays |
| `TaxServiceFinancialYearTest` | unit | April-March financial year helpers |
| `LoginAttemptServiceTest` | unit | Lockout threshold, expiry, reset, email normalisation |
| `DatabaseUrlTest` | unit | `mysql://` → JDBC conversion (Railway style), default parameters, percent-encoded credentials, rejection of other schemes |
| `AnnouncementIntegrationTest` | integration (H2 + Flyway) | Admin-only writes (401/403), author name from profile, trimming, pinned-first ordering, dashboard shows at most three, update/un-pin/delete, 404 and validation, 405 instead of 500 |
| `SchemaMappingTest` | integration (H2 + Flyway) | Every entity has a repository and every repository can read all mapped columns of its table |
| `MySqlCompatibilityIT` | integration, **real MySQL**, opt-in | Flyway on MySQL, Hibernate `ddl-auto=validate` of all entities, sign-up/announcement/dashboard round trip, UTC timestamps. Runs when `MYSQL_TEST_URL` is set (CI job `mysql`) |
| `ApiIntegrationTest` | integration (`@SpringBootTest`, MockMvc, H2 + Flyway) | Sign-up, login, lockout, refresh rotation and reuse, logout, authorisation boundaries, attendance flow, leave lifecycle (apply, overlap, validation, approve, balances, quota, isolation), employee administration |

The integration tests run the real application context and the real Flyway migrations on in-memory H2 in MySQL mode (`application-test.properties`).
H2 cannot prove column *type* compatibility with MySQL, which is why `MySqlCompatibilityIT` exists: run it locally with

```bash
docker run -d --name ls-mysql -e MYSQL_ROOT_PASSWORD=secret -e MYSQL_DATABASE=logsnap_test -p 3306:3306 mysql:8.4
MYSQL_TEST_URL='jdbc:mysql://localhost:3306/logsnap_test?connectionTimeZone=UTC&allowPublicKeyRetrieval=true&useSSL=false' \
MYSQL_TEST_USER=root MYSQL_TEST_PASSWORD=secret ./mvnw test -Dtest=MySqlCompatibilityIT
```

A JaCoCo report is written to `target/site/jacoco/index.html`.

Run one class: `./mvnw -Dtest=PayrollCalculatorTest test`.

## Frontend (`cd frontend && npm test`)

Vitest with jsdom. Covers formatters (INR grouping, financial year, durations), router matching, the API client
(bearer header, query building, error mapping, single refresh then retry, forced logout, no refresh loop),
and the form validators and pure helpers used by pages (sign-up, leave, employee form, calendar layout, directory filter), plus the CSV writer (quoting, formula-injection guard, negative numbers), the leave-calendar grid (Monday-first layout, weekends/holidays/optional holidays, approved vs pending, month boundaries), the announcement form rules and the payslip CSV columns.

## Manual smoke test

1. `./mvnw spring-boot:run` and `npm run dev` (sample data loads automatically).
2. Sign in as `priya.sharma@logsnap.com` / `Employee@123`: swipe in, apply for leave, open a payslip.
3. Sign in as `admin@logsnap.com` / `Admin@123`: approve the leave, run and publish payroll for last month.
4. As admin open **Announcements**, publish and pin one; as the employee it appears on Home and under Engage → Announcements. Open **Payroll → Slips → Export CSV**.
5. As the employee open **Leave** and check the calendar against your requests and the holiday list.
6. Resize the browser to phone width and open the navigation drawer.

## Conventions

- New business rules need a unit test; new endpoints need an integration test for the success and the main failure path.
- Tests must not depend on the current date; use the injected `Clock` or compute dates relative to "today" as the integration tests do.
