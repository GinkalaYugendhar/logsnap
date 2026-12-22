# Third-party notices

LogSnap is released under the [MIT License](LICENSE). It depends on the open source components below,
each used under its own licence. Versions are pinned in `pom.xml` and `frontend/package.json`.

| Component | Purpose | Licence |
|---|---|---|
| Spring Boot, Spring Framework, Spring Data, Spring Security | Backend framework | Apache-2.0 |
| Hibernate ORM | JPA implementation | LGPL-2.1 (runtime library, unmodified) |
| Flyway Community | Database migrations | Apache-2.0 |
| springdoc-openapi | OpenAPI / Swagger UI | Apache-2.0 |
| jjwt (JSON Web Token for Java) | JWT signing and parsing | Apache-2.0 |
| MySQL Connector/J | Production database driver | GPL-2.0 with the Universal FOSS Exception (see note below) |
| MySQL Server (docker image, not redistributed) | Production database | GPL-2.0 |
| H2 Database | Development and test database | MPL-2.0 / EPL-1.0 |
| Project Lombok | Compile-time boilerplate reduction | MIT |
| React, React DOM | Web client | MIT |
| Vite, @vitejs/plugin-react | Web client build tooling | MIT |
| Vitest, jsdom | Web client tests | MIT |
| ESLint and plugins | Linting | MIT |
| JaCoCo | Java coverage reporting | EPL-2.0 |

## Note on the MySQL driver licence

MySQL Connector/J is licensed under GPL-2.0 *with the Universal FOSS Exception*, which explicitly allows it to be
combined with software under MIT and other OSI-approved licences. The packaged application jar therefore remains
distributable under MIT terms. If your organisation cannot accept that exception, replace the dependency with the
LGPL-2.1 licensed MariaDB Connector/J (`org.mariadb.jdbc:mariadb-java-client`, JDBC URLs starting with
`jdbc:mariadb://`); it works with MySQL 8 servers. Flyway's `flyway-mysql` module needs no change.

## Trademarks

greytHR and any other product names mentioned are trademarks of their respective owners. LogSnap is an
independent implementation inspired by the general feature set of HR and payroll products. It contains no
code, assets, branding or data from any other product.

## Sample data

All people, dates and figures in `src/main/resources/data/dummy-data.json` are fictional.
