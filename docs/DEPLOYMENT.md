# Deployment

## Docker (anywhere)

```bash
docker build -t logsnap .
docker run -p 8080:8080 \
  -e JWT_SECRET="$(openssl rand -base64 48)" \
  -e DATABASE_URL="mysql://user:pass@host:3306/logsnap" \
  -e ADMIN_EMAIL=hr@yourcompany.com -e ADMIN_PASSWORD='choose-a-strong-one' \
  logsnap
```

The image runs the `prod` profile as a non-root user, exposes port 8080 and has a health check on `/actuator/health`.

`docker compose up --build` starts MySQL 8.4 and the app together (see `docker-compose.yml`).

Create your own database (not needed with compose) as utf8mb4, with a dedicated least-privilege user:

```sql
CREATE DATABASE logsnap CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'logsnap'@'%' IDENTIFIED BY '<strong password>';
GRANT ALL PRIVILEGES ON logsnap.* TO 'logsnap'@'%';   -- Flyway needs DDL rights on this schema
```

Percent-encode special characters of the password inside `DATABASE_URL` (`@` → `%40`, `:` → `%3A`, `/` → `%2F`), or use `SPRING_DATASOURCE_URL/USERNAME/PASSWORD` instead. Use TLS to a remote database (`...?sslMode=VERIFY_IDENTITY` in the JDBC URL).

## Railway

`railway.toml` builds from the Dockerfile and uses `/actuator/health` as the health check.

1. Create a project from the repository and add the **MySQL** plugin.
2. On the LogSnap service set `DATABASE_URL` to the plugin's connection URL (`${{MySQL.MYSQL_URL}}`); the app converts it to a JDBC URL automatically. Also set `JWT_SECRET` (32+ characters), `ADMIN_EMAIL` and `ADMIN_PASSWORD`. Optionally `ADMIN_SIGNUP_CODE`, `APP_TIMEZONE`.
3. Deploy. On first start Flyway creates the schema and the bootstrap admin is created.

## Production checklist

- [ ] `JWT_SECRET` is random, 32+ characters, stored in a secret manager, and differs per environment.
- [ ] `SEED_DATA=false` (the default in `prod`); the bootstrap admin password has been changed after first login.
- [ ] `ADMIN_SIGNUP_CODE` is empty unless you deliberately allow admin self-registration.
- [ ] TLS terminates in front of the app (load balancer or platform) and `CORS_ORIGINS` lists only your real origins.
- [ ] MySQL has automated backups (`mysqldump --single-transaction` or snapshots) and a restore has been rehearsed.
- [ ] The database user has rights only on the `logsnap` schema, and the connection uses TLS if the database is not on a private network.
- [ ] Optional safety net: run the first start of a new release with `JPA_DDL_AUTO=validate` to confirm the schema matches the code.
- [ ] Only one app instance, **or** login lockout moved to a shared store (see `LoginAttemptService`).
- [ ] Logs are shipped somewhere durable; they contain no passwords or tokens.
- [ ] Payroll output has been reconciled against your own calculation before real payments.

## Upgrades

Deploy the new image; Flyway applies pending migrations on startup. Take a database backup first for any release that contains a new `V*.sql` file.

## Hosting the client separately

Build with `npm run build` in `frontend/` and host `dist/` on any static host with an SPA fallback to `index.html`.
Set `VITE_API_URL` to the API origin at build time and add that origin to `CORS_ORIGINS`.
