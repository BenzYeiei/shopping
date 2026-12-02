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

### Run as Background Service

**Windows** — ใช้ `server.ps1` จาก `shopping/` directory:

```powershell
.\server.ps1 start    # start server ใน background
.\server.ps1 stop     # stop server
.\server.ps1 status   # ตรวจสอบสถานะ
.\server.ps1 log      # ดู log realtime
```

**Linux** — ใช้ `server.sh` จาก `shopping/` directory:

```bash
chmod +x server.sh    # ให้สิทธิ์ครั้งแรกครั้งเดียว
./server.sh start
./server.sh stop
./server.sh status
./server.sh log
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
├── server.ps1                               # Windows: start/stop/log server
├── server.sh                                # Linux: start/stop/log server
├── logs/                                    # สร้างอัตโนมัติตอน start (gitignored)
│   ├── app.log                              # log ปัจจุบัน
│   └── app.pid                              # PID ของ process ที่รันอยู่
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

## Logging

Log ถูกเขียนลงไฟล์โดย Logback อัตโนมัติ — ดูรายละเอียดได้ที่ `tutorial/logging.md`

- Log file: `shopping/logs/app.log`
- Rotate: ทุกวัน หรือเมื่อขนาดถึง 10MB
- เก็บไฟล์เก่า: 7 ไฟล์ (compress เป็น `.gz`)
- Level: `INFO` ทั่วไป, `DEBUG` สำหรับ `com.kritsanas.shopping`

## nginx (Frontend)

ใช้ `nginx.ps1` จาก `nginx/` directory แทน `ng serve` สำหรับสภาพแวดล้อมที่ไม่ใช่ dev:

```powershell
.\nginx.ps1 start    # copy config แล้ว start nginx
.\nginx.ps1 stop     # stop nginx
.\nginx.ps1 status   # ตรวจสอบสถานะ
.\nginx.ps1 reload   # copy config แล้ว reload (ไม่ต้อง restart)
.\nginx.ps1 log      # ดู nginx error log realtime
.\nginx.ps1 deploy   # ng build Angular
```

nginx อยู่ที่ `W:\nginx-1.31.10\` — ดูรายละเอียดได้ที่ `tutorial/nginx.md`

## Tutorial

เอกสารอธิบายการทำงานของระบบอยู่ใน `tutorial/`:

| ไฟล์ | เนื้อหา |
|---|---|
| `tutorial/authen.md` | โครงสร้างและ flow ของระบบ Authentication (JWT) |
| `tutorial/logging.md` | การตั้งค่า Logging และการใช้ server script |
| `tutorial/nginx.md` | การติดตั้งและใช้งาน nginx สำหรับ frontend |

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
