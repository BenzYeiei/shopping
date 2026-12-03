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
.\server.ps1 start      # start server ใน background (auto-kill process เดิมถ้าค้างอยู่)
.\server.ps1 stop       # stop server
.\server.ps1 restart    # stop + start ในขั้นตอนเดียว
.\server.ps1 status     # ตรวจสอบสถานะ (Maven + Java)
.\server.ps1 log        # ดู log realtime
.\server.ps1 build-cc   # clean compile
.\server.ps1 build-ci   # clean install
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

## Role System

| roleId | Name | สิทธิ์ |
|---|---|---|
| 1 | USER | admin-level — เห็น Orders, Sale, Create Product |
| 2 | ADMIN | super admin — ทุกอย่างของ role=1 + Create User |
| 3 | CUSTOMER | ดูได้เฉพาะ Home และ Product Detail |

DataInitializer insert role ตามลำดับ → id 1=USER, 2=ADMIN, 3=CUSTOMER

**Angular AuthService:**
- `isAdmin()` → `roleId === 1 || roleId === 2`
- `isSuperAdmin()` → `roleId === 2`

**Angular Route Guards:**
| Guard | ไฟล์ | เงื่อนไข | ใช้กับ route |
|---|---|---|---|
| `authGuard` | `auth/auth.guard.ts` | login แล้ว | home, product detail |
| `staffGuard` | `auth/staff.guard.ts` | `isAdmin()` (role 1,2) | orders, sale |
| `adminGuard` | `auth/admin.guard.ts` | `isSuperAdmin()` (role 2) | users/create |
| `guestGuard` | `auth/guest.guard.ts` | ไม่ได้ login | sign-in, sign-up |

**Backend Security (SecurityConfig):**
| Endpoint | สิทธิ์ |
|---|---|
| `POST /auth/register` | public — สร้างได้เฉพาะ customer (roleId=3 ถูก force) |
| `POST /v1/users` | `ROLE_ADMIN` เท่านั้น (role=2) |
| `GET /v1/images/**` | public |
| `/auth/**` | public |
| ทุก endpoint อื่น | authenticated |

## Architecture

```
(root)/
├── docker-compose.yml
├── nginx/
│   ├── nginx.conf                           # nginx config
│   └── nginx.ps1                            # Windows: start/stop/reload/deploy nginx
├── store-shop/                              # Angular frontend
│   ├── proxy.conf.json                      # dev proxy (/v1, /auth → localhost:8080)
│   └── src/app/
│       ├── auth/                            # guards + sign-in/sign-up + auth.service
│       │   ├── auth.guard.ts                # login แล้ว
│       │   ├── staff.guard.ts               # isAdmin() — role 1,2
│       │   ├── admin.guard.ts               # isSuperAdmin() — role 2 only
│       │   └── guest.guard.ts               # ไม่ได้ login
│       ├── home/                            # product list + search + category filter
│       ├── product/product-detail/          # product detail
│       ├── order/                           # order-list + order-detail
│       ├── sale/                            # sale POS page
│       ├── user/create-user/                # admin-only create user page
│       └── shared/navbar/                   # navbar component
└── shopping/                                # Spring Boot backend
    ├── pom.xml
    ├── server.ps1                           # Windows: start/stop/log server (stop kills all PIDs on :8080)
    ├── server.sh                            # Linux: start/stop/log server
    ├── logs/                                # สร้างอัตโนมัติตอน start (gitignored)
    │   ├── app.log                          # log ปัจจุบัน
    │   └── app.pid                          # PID ของ process ที่รันอยู่
    └── src/main/java/com/kritsanas/shopping/
        ├── api/                             # REST controllers
        ├── config/                          # Security, JWT filter, DataInitializer
        ├── dto/request|response/            # DTOs
        ├── jpa/                             # Spring Data repositories
        ├── model/                           # JPA entities (extends BaseModel)
        │   ├── common/BaseModel.java        # id, activeFlag, createdBy/Date, updatedBy/Date
        │   ├── user/, role/, product/
        │   ├── order/Order.java             # orders table — code, totalAmount, totalQuantity, confirmed
        │   └── order/OrderDetail.java       # order_details — quantity, unitPrice, subtotal
        └── service/
            ├── tool/CreateTool.java         # stamp BaseModel fields จาก SecurityContextHolder
            ├── tool/UpdateTool.java
            ├── tool/DeleteTool.java
            ├── OrderService.java            # confirmed=false ถ้า customer สร้าง
            └── OrderDetailService.java      # deduct stock + recalculate order totals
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
| `tutorial/spring.md` | โครงสร้างและ concept ของ Spring Boot ในโปรเจกต์ |
| `tutorial/image-urlId.md` | ระบบจัดการ image และ URL ID |

## Unit Testing

### Test Dependencies (pom.xml)

```xml
<!-- H2 — embedded DB สำหรับ @DataJpaTest -->
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>test</scope>
</dependency>
<!-- Spring Security test — @WithMockUser -->
<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

### Spring Boot 4.x — Package ที่เปลี่ยน

Spring Boot 4.x ย้าย test annotation ไปอยู่ package ใหม่ ต้องใช้ import ด้านล่างนี้เท่านั้น:

| Annotation | Package |
|---|---|
| `@DataJpaTest` | `org.springframework.boot.data.jpa.test.autoconfigure` |
| `TestEntityManager` | `org.springframework.boot.jpa.test.autoconfigure` |
| `@WebMvcTest` | `org.springframework.boot.webmvc.test.autoconfigure` |
| `@MockitoBean` | `org.springframework.test.context.bean.override.mockito` |

> `@MockBean` (Spring Boot 3.x) → `@MockitoBean` (Spring Boot 4.x / Spring Framework 7.x)

### Pattern แต่ละ Layer

**Tool Services** (`@ExtendWith(MockitoExtension.class)`)

`CreateTool` / `UpdateTool` / `DeleteTool` อ่าน username จาก `SecurityContextHolder` — ต้อง mock ก่อนทุก test:

```java
@BeforeEach
void setUp() {
    Authentication auth = mock(Authentication.class);
    when(auth.getName()).thenReturn("admin");
    SecurityContextHolder.getContext().setAuthentication(auth);
}

@AfterEach
void tearDown() {
    SecurityContextHolder.clearContext();
}
```

**Repository** (`@DataJpaTest`)

ใช้ `TestEntityManager` persist ข้อมูล แล้วเรียก repository method ทดสอบ

**Service** (`@ExtendWith(MockitoExtension.class)`)

Mock repository + tool beans ทั้งหมด ไม่โหลด Spring context

**Controller** (`@WebMvcTest`)

`JwtAuthFilter` เป็น `@Component` ที่ถูก scan และถูกใส่ใน security filter chain — ถ้าไม่ configure ให้ pass through จะไม่มี request ถึง controller เลย:

```java
@MockitoBean JwtAuthFilter jwtAuthFilter;
// จำเป็น: mock ต้อง pass request ต่อ ไม่งั้น handler = null
@BeforeEach
void setUp() throws Exception {
    doAnswer(inv -> {
        inv.getArgument(2, FilterChain.class)
           .doFilter(inv.getArgument(0, ServletRequest.class),
                     inv.getArgument(1, ServletResponse.class));
        return null;
    }).when(jwtAuthFilter).doFilter(any(), any(), any());
}
```

Security beans ที่ต้อง mock ใน controller test ทุกไฟล์:

```java
@MockitoBean JwtAuthFilter jwtAuthFilter;
@MockitoBean JwtService jwtService;
@MockitoBean UserService userService;
@MockitoBean PasswordEncoder passwordEncoder;
```

ใช้ `@WithMockUser` บน test method ที่ต้องการ authenticated context

## Angular Unit Testing

Test runner: **Vitest** — รันจาก `store-shop/` directory

```bash
ng test --watch=false
ng test --watch=false --include="**/auth.service.spec.ts"
```

### Pattern แต่ละ Layer

**Service** — `provideHttpClient()` + `provideHttpClientTesting()`

```typescript
beforeEach(() => {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  });
  service = TestBed.inject(AuthService);
  http = TestBed.inject(HttpTestingController);
  localStorage.clear();
});
afterEach(() => { http.verify(); localStorage.clear(); });
```

**Guard** — Guard เป็น function ต้องใช้ `TestBed.runInInjectionContext()`

```typescript
const result = TestBed.runInInjectionContext(() => authGuard());
```

**Interceptor** — ใส่ใน `withInterceptors([...])`

```typescript
providers: [
  provideHttpClient(withInterceptors([authInterceptor])),
  provideHttpClientTesting(),
  provideRouter([]),
]
```

### Spy — Vitest

```typescript
vi.spyOn(router, 'navigate').mockResolvedValue(true);  // ต้อง mock เสมอ ไม่งั้น NG04002
vi.spyOn(service, 'isTokenExpiringSoon').mockReturnValue(true);
expect(spy).toHaveBeenCalledWith(['/sign-in']);
```

### Helper — JWT จำลอง

```typescript
function makeToken(expOffsetMs: number): string {
  const exp = Math.floor((Date.now() + expOffsetMs) / 1000);
  return `h.${btoa(JSON.stringify({ sub: 'u', exp }))}.s`;
}
// makeToken(5 * 60 * 1000)  → เหลือ 5 นาที (ใกล้หมด)
// makeToken(-1000)           → หมดอายุแล้ว
```

## Deploy Plan (planned, not implemented)

- Jenkins อยู่บนเครื่องแยก (same network)
- GitHub webhook trigger Jenkins เมื่อ merge เข้า `deploy` branch
- Branch strategy: `main` = dev, `deploy` = production trigger
- พิจารณา k8s ในอนาคต — ถ้าไป k8s จะต้องสร้าง Dockerfile และเปลี่ยน approach จาก artifact deploy เป็น container image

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
