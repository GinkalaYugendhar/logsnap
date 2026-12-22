-- LogSnap schema for MySQL 8 (also runs on H2 in MySQL mode for local development and tests).
--
-- Conventions
--  * Foreign keys are declared as explicit CONSTRAINT ... FOREIGN KEY clauses. MySQL parses but silently
--    IGNORES the inline "column REFERENCES table(id)" form, which would leave the tables without any FK.
--  * All timestamps are DATETIME(6) holding UTC (the application sets hibernate.jdbc.time_zone=UTC).
--  * Storage engine and character set are the server defaults (InnoDB / utf8mb4 on MySQL 8). Create the
--    database with:  CREATE DATABASE logsnap CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE departments (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT uq_departments_name UNIQUE (name)
);

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    email         VARCHAR(190) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE employees (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    user_id         BIGINT         NOT NULL,
    employee_code   VARCHAR(20)    NOT NULL,
    first_name      VARCHAR(60)    NOT NULL,
    last_name       VARCHAR(60)    NOT NULL,
    phone           VARCHAR(20),
    designation     VARCHAR(100),
    department_id   BIGINT,
    manager_id      BIGINT,
    date_of_joining DATE           NOT NULL,
    date_of_birth   DATE,
    gender          VARCHAR(20),
    location        VARCHAR(100),
    annual_ctc      DECIMAL(14, 2) NOT NULL DEFAULT 0,
    active          BOOLEAN        NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uq_employees_user UNIQUE (user_id),
    CONSTRAINT uq_employees_code UNIQUE (employee_code),
    CONSTRAINT fk_employees_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_employees_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_employees_manager FOREIGN KEY (manager_id) REFERENCES employees (id)
);
CREATE INDEX idx_employees_department ON employees (department_id);
CREATE INDEX idx_employees_manager ON employees (manager_id);

CREATE TABLE attendance (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    employee_id  BIGINT      NOT NULL,
    work_date    DATE        NOT NULL,
    check_in     DATETIME(6),
    check_out    DATETIME(6),
    status       VARCHAR(20) NOT NULL,
    work_minutes INT,
    PRIMARY KEY (id),
    CONSTRAINT uq_attendance_employee_date UNIQUE (employee_id, work_date),
    CONSTRAINT fk_attendance_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
);
CREATE INDEX idx_attendance_date ON attendance (work_date);

CREATE TABLE leave_requests (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    employee_id    BIGINT       NOT NULL,
    leave_type     VARCHAR(20)  NOT NULL,
    start_date     DATE         NOT NULL,
    end_date       DATE         NOT NULL,
    days           INT          NOT NULL,
    reason         VARCHAR(500) NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    reviewed_by_id BIGINT,
    review_comment VARCHAR(500),
    created_at     DATETIME(6)  NOT NULL,
    reviewed_at    DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_leave_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_leave_reviewer FOREIGN KEY (reviewed_by_id) REFERENCES employees (id)
);
CREATE INDEX idx_leave_employee ON leave_requests (employee_id);
CREATE INDEX idx_leave_status ON leave_requests (status);

CREATE TABLE payrolls (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    pay_month      INT            NOT NULL,
    pay_year       INT            NOT NULL,
    status         VARCHAR(20)    NOT NULL,
    employee_count INT            NOT NULL,
    total_gross    DECIMAL(16, 2) NOT NULL,
    total_net      DECIMAL(16, 2) NOT NULL,
    processed_at   DATETIME(6)    NOT NULL,
    published_at   DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_payroll_period UNIQUE (pay_year, pay_month)
);

CREATE TABLE salary_slips (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    payroll_id        BIGINT         NOT NULL,
    employee_id       BIGINT         NOT NULL,
    pay_month         INT            NOT NULL,
    pay_year          INT            NOT NULL,
    days_in_month     INT            NOT NULL,
    lop_days          DECIMAL(4, 1)  NOT NULL,
    basic             DECIMAL(14, 2) NOT NULL,
    hra               DECIMAL(14, 2) NOT NULL,
    special_allowance DECIMAL(14, 2) NOT NULL,
    gross             DECIMAL(14, 2) NOT NULL,
    pf                DECIMAL(14, 2) NOT NULL,
    professional_tax  DECIMAL(14, 2) NOT NULL,
    income_tax        DECIMAL(14, 2) NOT NULL,
    lop_deduction     DECIMAL(14, 2) NOT NULL,
    total_deductions  DECIMAL(14, 2) NOT NULL,
    net_pay           DECIMAL(14, 2) NOT NULL,
    generated_at      DATETIME(6)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_slip_employee_period UNIQUE (employee_id, pay_year, pay_month),
    CONSTRAINT fk_slip_payroll FOREIGN KEY (payroll_id) REFERENCES payrolls (id),
    CONSTRAINT fk_slip_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
);
CREATE INDEX idx_slip_payroll ON salary_slips (payroll_id);

CREATE TABLE refresh_tokens (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    token       VARCHAR(100) NOT NULL,
    user_id     BIGINT       NOT NULL,
    expiry_date DATETIME(6)  NOT NULL,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uq_refresh_token UNIQUE (token),
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE INDEX idx_refresh_user ON refresh_tokens (user_id);

CREATE TABLE holidays (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(120) NOT NULL,
    holiday_date DATE         NOT NULL,
    optional     BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uq_holidays_date UNIQUE (holiday_date)
);

CREATE TABLE service_requests (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    employee_id  BIGINT         NOT NULL,
    request_type VARCHAR(20)    NOT NULL,
    category     VARCHAR(80),
    subject      VARCHAR(200)   NOT NULL,
    description  VARCHAR(2000),
    amount       DECIMAL(14, 2),
    status       VARCHAR(20)    NOT NULL,
    response     VARCHAR(1000),
    created_at   DATETIME(6)    NOT NULL,
    updated_at   DATETIME(6)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_requests_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
);
CREATE INDEX idx_requests_employee ON service_requests (employee_id);
CREATE INDEX idx_requests_status ON service_requests (status);

CREATE TABLE kudos (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    from_employee_id BIGINT       NOT NULL,
    to_employee_id   BIGINT       NOT NULL,
    badge            VARCHAR(40)  NOT NULL,
    message          VARCHAR(500) NOT NULL,
    created_at       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_kudos_from FOREIGN KEY (from_employee_id) REFERENCES employees (id),
    CONSTRAINT fk_kudos_to FOREIGN KEY (to_employee_id) REFERENCES employees (id)
);
CREATE INDEX idx_kudos_to ON kudos (to_employee_id);

CREATE TABLE posts (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    author_id  BIGINT        NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_posts_author FOREIGN KEY (author_id) REFERENCES employees (id)
);
CREATE INDEX idx_posts_created ON posts (created_at);

CREATE TABLE post_likes (
    post_id     BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    PRIMARY KEY (post_id, employee_id),
    CONSTRAINT fk_post_likes_post FOREIGN KEY (post_id) REFERENCES posts (id) ON DELETE CASCADE,
    CONSTRAINT fk_post_likes_employee FOREIGN KEY (employee_id) REFERENCES employees (id) ON DELETE CASCADE
);

CREATE TABLE tax_declarations (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    employee_id     BIGINT         NOT NULL,
    financial_year  VARCHAR(10)    NOT NULL,
    tax_section     VARCHAR(20)    NOT NULL,
    description     VARCHAR(200),
    amount          DECIMAL(14, 2) NOT NULL,
    status          VARCHAR(20)    NOT NULL,
    proof_reference VARCHAR(200),
    created_at      DATETIME(6)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_tax_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
);
CREATE INDEX idx_tax_employee_fy ON tax_declarations (employee_id, financial_year);

CREATE TABLE announcements (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    title       VARCHAR(150) NOT NULL,
    body        VARCHAR(2000) NOT NULL,
    author_name VARCHAR(150) NOT NULL,
    pinned      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
);
CREATE INDEX idx_announcements_pinned_created ON announcements (pinned, created_at);
