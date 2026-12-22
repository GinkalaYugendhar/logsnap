# Database

**MySQL 8** (InnoDB, utf8mb4). The schema is created and evolved only through Flyway migrations in
`src/main/resources/db/migration`. For zero-setup development and the automated tests the very same SQL runs on
**H2 in MySQL mode**, so the migration must stay within the SQL subset both understand.

**Rules for changes:** never edit a migration that has been applied anywhere; add `V2__description.sql` instead.

## How entity/schema agreement is verified

| Check | Where | What it proves |
|---|---|---|
| `SchemaMappingTest` | every `./mvnw verify` (H2) | every entity has a repository and every repository can `SELECT` all mapped columns from its table: catches missing or renamed tables/columns |
| `MySqlCompatibilityIT` | CI job `mysql` (real MySQL 8.4), or locally with `MYSQL_TEST_URL` | Flyway runs on real MySQL, Hibernate **validates** every column type (enums, timestamps, booleans, decimals) and sign-up / announcement / dashboard flows round-trip |
| `JPA_DDL_AUTO=validate` | optional at runtime | same validation on your own database at start-up (default is `none` so a type quirk can never block a first start) |

```mermaid
erDiagram
    USERS ||--|| EMPLOYEES : "has profile"
    USERS ||--o{ REFRESH_TOKENS : owns
    DEPARTMENTS ||--o{ EMPLOYEES : contains
    EMPLOYEES ||--o{ EMPLOYEES : "manages"
    EMPLOYEES ||--o{ ATTENDANCE : records
    EMPLOYEES ||--o{ LEAVE_REQUESTS : submits
    EMPLOYEES ||--o{ SALARY_SLIPS : receives
    PAYROLLS ||--o{ SALARY_SLIPS : contains
    EMPLOYEES ||--o{ SERVICE_REQUESTS : raises
    EMPLOYEES ||--o{ TAX_DECLARATIONS : declares
    EMPLOYEES ||--o{ POSTS : writes
    POSTS ||--o{ POST_LIKES : has
    EMPLOYEES ||--o{ KUDOS : "gives / receives"

    USERS { bigint id PK
            varchar email UK
            varchar password_hash
            varchar role
            boolean enabled }
    EMPLOYEES { bigint id PK
                bigint user_id FK
                varchar employee_code UK
                bigint department_id FK
                bigint manager_id FK
                date date_of_joining
                decimal annual_ctc
                boolean active }
    ATTENDANCE { bigint id PK
                 bigint employee_id FK
                 date work_date
                 datetime check_in
                 datetime check_out
                 varchar status
                 int work_minutes }
    LEAVE_REQUESTS { bigint id PK
                     bigint employee_id FK
                     varchar leave_type
                     date start_date
                     date end_date
                     int days
                     varchar status }
    PAYROLLS { bigint id PK
               int pay_year
               int pay_month
               varchar status }
    SALARY_SLIPS { bigint id PK
                   bigint payroll_id FK
                   bigint employee_id FK
                   decimal gross
                   decimal net_pay }
    ANNOUNCEMENTS { bigint id PK
                    varchar title
                    varchar body
                    varchar author_name
                    boolean pinned
                    datetime created_at }
```

`announcements` stands alone on purpose: `author_name` is copied from the author's profile at publish time, so a notice
stays attributed even if the author is later deactivated. Pinned notices sort first, then newest first.

## Integrity constraints worth knowing

| Table | Constraint | Purpose |
|---|---|---|
| `attendance` | unique `(employee_id, work_date)` | One record per person per day; protects against double swipes under concurrency. |
| `payrolls` | unique `(pay_year, pay_month)` | One payroll run per month. |
| `salary_slips` | unique `(employee_id, pay_year, pay_month)` | One payslip per person per month. |
| `holidays` | unique `holiday_date` | One holiday per date. |
| `users` | unique `email` (stored lower-case) | Login identifier. |
| `employees` | unique `user_id`, `employee_code` | One profile per account. |

## MySQL specifics

- **Foreign keys are explicit** `CONSTRAINT ... FOREIGN KEY` clauses. MySQL silently *ignores* the inline `col BIGINT REFERENCES t(id)` form, which would leave a schema with no FKs at all.
- **Create the database as utf8mb4:** `CREATE DATABASE logsnap CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;` (the Docker image is started with these defaults). Migrations deliberately do not set `ENGINE`/`CHARSET` so the same file runs on H2.
- **Case-insensitive text comparison** is the MySQL default: unique e-mails and department names are case-insensitive at the database level too. The only case-sensitive secret, the refresh token, is re-checked exactly in Java (`RefreshTokenService`).
- Booleans are `BOOLEAN` (= `TINYINT(1)`), enums are stored as `VARCHAR` (the entities pin `@JdbcTypeCode(VARCHAR)` so Hibernate does not expect native `ENUM` columns).

## Money and time

- Money columns are `DECIMAL(14,2)`; the code uses `BigDecimal` with `HALF_UP` rounding.
- Every timestamp is `DATETIME(6)` holding **UTC** (`hibernate.jdbc.time_zone=UTC`, JDBC `connectionTimeZone=UTC`). `DATETIME` is used rather than `TIMESTAMP` to avoid MySQL's session-time-zone conversion and the 2038 limit. Attendance swipe times are local date-times in the business time zone (`app.timezone`).
- Day-based rules ("today", payroll month) use the application `Clock`, not the database clock.

## Backups and retention

Back up MySQL with `mysqldump --single-transaction --routines logsnap > logsnap.sql` (restore: `mysql logsnap < logsnap.sql`) or your host's snapshots. Payroll and attendance records are financial and
employment records: define a retention policy that matches your local legal requirements before deleting anything.

## Moving from PostgreSQL

The previous release ran on PostgreSQL with a different schema file. There is no automatic converter. For a system that
already holds data: create the MySQL database with Flyway (start the app once), export the old tables as CSV
(`COPY ... TO`), and load them with `LOAD DATA`/`INSERT` in dependency order (`departments`, `users`, `employees`,
`attendance`, `leave_requests`, `payrolls`, `salary_slips`, `holidays`, `service_requests`, `posts`, `kudos`,
`tax_declarations`). Convert timestamps to UTC, keep `users.password_hash` untouched (BCrypt hashes are portable) and revoke
refresh tokens (`DELETE FROM refresh_tokens`) so everybody signs in again.
