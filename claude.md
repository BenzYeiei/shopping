# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.
- แก้ไขคำผิดให้เป็นคำถูกให้ด้วย

## Project

Spring Boot 4.2.0 REST API / web application with PostgreSQL database access.

- **Language:** Java 25
- **Framework:** Spring Boot 4.2.0 (Spring MVC)
- **Data Access:** Spring Data JPA (Hibernate)
- **Database:** PostgreSQL
- **Build Tool:** Maven Wrapper (downloads 3.10.1) — system Maven 3.9.11 also works
- **Utilities:** Lombok

The actual project source is in the `shopping/` subdirectory.

## Commands

Run all commands from `shopping/` directory using the Maven Wrapper.

```bash
# Run dev server
mvnw.cmd spring-boot:run

# Build (skip tests)
mvnw.cmd clean package -DskipTests

# Run all tests
mvnw.cmd test

# Run a single test class
mvnw.cmd test -Dtest=ShoppingApplicationTests

# Run a single test method
mvnw.cmd test -Dtest=ShoppingApplicationTests#contextLoads

# Compile only
mvnw.cmd compile
```

## Dependencies

**Main:**
| Dependency | Purpose |
|---|---|
| `spring-boot-starter-webmvc` | Spring MVC — synchronous REST controllers |
| `spring-boot-starter-data-jpa` | Spring Data JPA + Hibernate ORM |
| `postgresql` (runtime) | PostgreSQL driver |
| `lombok` (optional) | Annotation-based boilerplate (`@Data`, `@Builder`, etc.) |

**Test:**
| Dependency | Purpose |
|---|---|
| `spring-boot-starter-webmvc-test` | MockMvc for controller layer testing |
| `spring-boot-starter-data-jpa-test` | JPA test slice (`@DataJpaTest`) with embedded DB |

Lombok annotation processing is explicitly configured in `maven-compiler-plugin` for both `compile` and `test-compile` phases.

## Architecture

```
shopping/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/kritsanas/shopping/
    │   │   └── ShoppingApplication.java      # Entry point (@SpringBootApplication)
    │   └── resources/
    │       └── application.yaml              # Spring config
    └── test/
        └── java/com/kritsanas/shopping/
            └── ShoppingApplicationTests.java
```

## Docker

```bash
docker compose up -d    # start postgres + pgadmin
docker compose down     # stop
```

| Service | URL | Credentials |
|---|---|---|
| PostgreSQL | `localhost:5432` | `shopping` / `shopping` |
| pgAdmin 4 | `http://localhost:5050` | `admin@shopping.com` / `admin` |

PostgreSQL data is stored in `./postgres/` (bind mount to `/var/lib/postgresql`). PostgreSQL 18+ requires mounting at `/var/lib/postgresql` (not `/var/lib/postgresql/data`) so the engine manages its own subdirectory.

**Database configuration** — add to `application.yaml` before first run:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/shopping
    username: shopping
    password: shopping
```
