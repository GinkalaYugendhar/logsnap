# Contributing to LogSnap

Thanks for helping improve LogSnap.

## Getting set up

See the [README](README.md#quick-start). You need JDK 21, Maven 3.9+ and Node 20+.

## Workflow

1. Fork and create a branch: `feature/<short-name>` or `fix/<short-name>`.
2. Make focused changes; keep unrelated refactors out of the same pull request.
3. Add or update tests (see [docs/TESTING.md](docs/TESTING.md)).
4. Run everything locally before opening the PR:
   ```bash
   ./mvnw verify
   cd frontend && npm run lint && npm test && npm run build
   ```
5. Open a pull request using the template. CI must be green.

## Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org/): `feat: ...`, `fix: ...`, `docs: ...`, `test: ...`, `refactor: ...`, `chore: ...`.

## Code guidelines

**Backend**
- Controllers stay thin; business rules live in services; use `@Transactional` at the service layer.
- Never expose entities from controllers; use DTOs.
- Use the injected `Clock`, never `LocalDate.now()` directly.
- Schema changes need a new Flyway migration (`V<n>__description.sql`); never edit an applied one. Write MySQL-compatible SQL that H2 in MySQL mode also accepts: explicit `FOREIGN KEY` constraints (MySQL ignores inline `REFERENCES`), `DATETIME(6)` for timestamps, no `ENGINE=`/`CHARSET=` clauses, no MySQL-only functions. `SchemaMappingTest` fails if an entity and the schema disagree.
- Money is `BigDecimal` with explicit rounding.
- Throw the typed exceptions in `exception/`; do not return ad-hoc error bodies.

**Frontend**
- Function components and hooks; no new runtime dependency without discussion.
- All HTTP goes through `lib/api.js`.
- Keep pages responsive (check at 390 px and 1366 px) and usable in dark mode.
- Pure logic goes in exported helpers so it can be unit tested.

## Reporting bugs and requesting features

Use the issue templates. For security problems, follow [SECURITY.md](SECURITY.md) instead of opening a public issue.

By contributing you agree that your contributions are licensed under the [MIT License](LICENSE).
