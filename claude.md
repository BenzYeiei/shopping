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

## Keycloak

**Version:** 26 · **URL (dev):** `http://localhost:8180` · **Realm:** `Shopping` (capital S)

| Item | Value |
|---|---|
| Admin console | `http://localhost:8180/admin` — `admin` / `admin` |
| Client | `shopping-angular` (Public, PKCE Authorization Code Flow) |
| Realm roles | `USER`, `ADMIN`, `CUSTOMER` |
| Login theme | `shopping` (custom FreeMarker templates in `keycloak-themes/`) |

**Auth flow (Angular → Spring Boot):**
1. `keycloak.init({ pkceMethod: 'S256' })` — ใน `provideAppInitializer` ก่อน bootstrap
2. ถ้า `authenticated` → POST `/auth/me` เพื่อ sync user ลง local DB (upsert by `keycloakId`)
3. ทุก HTTP request แนบ `Authorization: Bearer <token>` ผ่าน `authInterceptor`
4. Spring Boot validate JWT via JWKS (issuer-uri) แล้วแปลง realm roles ผ่าน `KeycloakJwtConverter`

**keycloak.ts (Angular):**
```typescript
export const keycloak = new Keycloak({
  url: 'http://localhost:8180',
  realm: 'Shopping',
  clientId: 'shopping-angular',
});
```

**User migration** — `shopping/migrate-users.ps1` ย้าย user จาก PostgreSQL เข้า Keycloak พร้อม bcrypt hash:
```powershell
# รันจาก shopping/ directory
.\migrate-users.ps1
```
Script filter `WHERE keycloak_id IS NULL` → idempotent, รันซ้ำได้ปลอดภัย

## Role System

| Role name | สิทธิ์ |
|---|---|
| `USER` | admin-level — เห็น Orders, Sale, Create Product |
| `ADMIN` | super admin — ทุกอย่างของ USER + Create User |
| `CUSTOMER` | ดูได้เฉพาะ Home และ Product Detail |

Roles เป็น **Keycloak realm roles** — ไม่ใช่ DB roleId อีกต่อไป

**Angular AuthService:**
- `isAdmin()` → `keycloak.hasRealmRole('USER') || keycloak.hasRealmRole('ADMIN')`
- `isSuperAdmin()` → `keycloak.hasRealmRole('ADMIN')`

**Angular Route Guards:**
| Guard | ไฟล์ | เงื่อนไข | ใช้กับ route |
|---|---|---|---|
| `authGuard` | `auth/auth.guard.ts` | login แล้ว | home, product detail |
| `staffGuard` | `auth/staff.guard.ts` | `isAdmin()` (USER หรือ ADMIN) | orders, sale, purchase-orders, suppliers |
| `adminGuard` | `auth/admin.guard.ts` | `isSuperAdmin()` (ADMIN เท่านั้น) | users/create |
| `guestGuard` | `auth/guest.guard.ts` | ไม่ได้ login | sign-in, sign-up |

**Backend Security (SecurityConfig — OAuth2 Resource Server):**
| Endpoint | สิทธิ์ |
|---|---|
| `POST /auth/me` | authenticated — sync Keycloak user → local DB |
| `POST /v1/users` | `ROLE_ADMIN` เท่านั้น — สร้าง user ใน Keycloak + DB |
| `GET /v1/images/**` | public |
| ทุก endpoint อื่น | authenticated |

## Lookup Status

`LookupStatusMaster` เป็น self-referencing tree table เก็บสถานะทั้งหมดในระบบ — `parent` คือ group, children คือ status จริง

| Group code | สมาชิก (code) | ใช้กับ |
|---|---|---|
| `ORDER_STATUS` | `DRAFT`, `CONFIRMED`, `CANCELLED` | `Order.status` |
| `PO_STATUS` | `PENDING`, `PARTIAL`, `RECEIVED`, `CANCELLED` | `PurchaseOrder.status` |

**Key points:**
- `code` ไม่มี `unique` constraint — "CANCELLED" ซ้ำได้ข้ามกลุ่ม
- ค้นหาด้วย `findByCodeAndParent_Code(code, parentCode)` เสมอ
- Seed ผ่าน `DataInitializer implements ApplicationRunner` — idempotent (check ก่อน insert)
- Angular ใช้ `GET /v1/lookup/{parentCode}` → `LookupStatus[]` interface ใน `shared/lookup.model.ts`

Spring Boot validate JWT โดย fetch JWKS จาก `issuer-uri` อัตโนมัติ — ไม่มี `JwtAuthFilter` อีกต่อไป
Roles อ่านจาก `realm_access.roles` ใน JWT claim ผ่าน `KeycloakJwtConverter`

## Architecture

```
(root)/
├── docker-compose.yml                       # postgres + pgadmin + keycloak
├── keycloak-themes/shopping/login/          # custom Keycloak login UI (FreeMarker)
│   ├── theme.properties                     # parent=keycloak, styles=styles.css
│   ├── login.ftl                            # sign-in page
│   ├── login-update-password.ftl            # change-password page (AIA + required action)
│   └── resources/css/styles.css            # theme stylesheet (ใช้สำหรับ PatternFly pages)
├── nginx/
│   ├── nginx.conf                           # nginx config
│   └── nginx.ps1                            # Windows: start/stop/reload/deploy nginx
├── store-shop/                              # Angular frontend (keycloak-js PKCE flow)
│   ├── proxy.conf.json                      # dev proxy (/v1, /auth → localhost:8080)
│   └── src/app/
│       ├── app.config.ts                    # provideAppInitializer: keycloak.init + /auth/me sync
│       ├── auth/
│       │   ├── keycloak.ts                  # Keycloak instance (url, realm=Shopping, clientId)
│       │   ├── auth.service.ts              # login/logout/changePassword/isAdmin/isSuperAdmin
│       │   ├── auth.interceptor.ts          # แนบ Bearer token; updateToken(30) ก่อนทุก request
│       │   ├── auth.guard.ts                # login แล้ว
│       │   ├── staff.guard.ts               # isAdmin() — USER หรือ ADMIN role
│       │   ├── admin.guard.ts               # isSuperAdmin() — ADMIN role only
│       │   ├── guest.guard.ts               # ไม่ได้ login
│       │   ├── sign-in/                     # redirect ไป keycloak.login() — ไม่มี form เอง
│       │   └── sign-up/                     # redirect ไป keycloak.register()
│       ├── home/                            # product list + search + category filter
│       ├── product/product-detail/          # product detail
│       ├── order/                           # order-list + order-detail (status badge จาก LookupStatus)
│       ├── sale/                            # sale POS page
│       ├── user/create-user/                # ADMIN-only — POST /v1/users → Keycloak + DB
│       ├── supplier/                        # supplier-list + supplier-form (create/edit)
│       ├── purchase-order/                  # purchase-order-list + create + detail
│       │   ├── purchase-order-list/         # ตาราง PO พร้อม status badge
│       │   ├── purchase-order-create/       # dynamic item rows, computed total
│       │   └── purchase-order-detail/       # forkJoin PO+receives, receive modal, receive history
│       └── shared/
│           ├── lookup.model.ts              # LookupStatus interface { id, code, name, sortOrder }
│           └── navbar/                      # navbar: Store Shop | POS▾ | Purchase Orders▾ | … | Logout
└── shopping/                                # Spring Boot backend (OAuth2 Resource Server)
    ├── pom.xml
    ├── migrate-users.ps1                    # ย้าย PostgreSQL users → Keycloak (bcrypt, roles)
    ├── server.ps1                           # Windows: start/stop/log server
    ├── server.sh                            # Linux: start/stop/log server
    ├── logs/                                # สร้างอัตโนมัติตอน start (gitignored)
    │   ├── app.log
    │   └── app.pid
    └── src/main/java/com/kritsanas/shopping/
        ├── api/
        │   ├── AuthController.java          # POST /auth/me — sync Keycloak → local DB
        │   ├── UserController.java          # POST /v1/users (ROLE_ADMIN)
        │   ├── LookupController.java        # GET /v1/lookup/{parentCode}
        │   ├── SupplierController.java      # CRUD /v1/suppliers
        │   └── PurchaseOrderController.java # CRUD /v1/purchase-orders + POST /{id}/receive + GET /{id}/receives
        ├── config/
        │   ├── SecurityConfig.java          # OAuth2 Resource Server + KeycloakJwtConverter
        │   ├── KeycloakJwtConverter.java    # แปลง realm_access.roles → ROLE_* authorities
        │   ├── KeycloakAdminProperties.java # @ConfigurationProperties prefix=keycloak.admin
        │   └── DataInitializer.java         # ApplicationRunner — seed ORDER_STATUS + PO_STATUS (idempotent)
        ├── dto/request|response/
        ├── jpa/
        ├── model/
        │   ├── common/BaseModel.java        # id, activeFlag, createdBy/Date, updatedBy/Date
        │   ├── user/User.java               # keycloakId (unique), username, email — ไม่มี password/role
        │   ├── lookup/LookupStatusMaster.java  # self-referencing tree; code ไม่มี unique (ซ้ำข้ามกลุ่มได้)
        │   ├── supplier/Supplier.java       # code(unique), name, contact, address, taxId, paymentTerms
        │   ├── product/
        │   ├── order/Order.java             # orders — code, totalAmount, totalQuantity, status→LookupStatusMaster
        │   ├── order/OrderDetail.java       # order_details — quantity, unitPrice, subtotal
        │   ├── purchase/PurchaseOrder.java  # code(unique,11), status→LookupStatusMaster, supplier, totals
        │   ├── purchase/PurchaseOrderItem.java  # orderedQuantity, receivedQuantity, unitCost, subtotal
        │   ├── purchase/ReceivePo.java      # code(unique,11), notes, receivedDate, FK→PurchaseOrder
        │   └── purchase/ReceivePoItem.java  # quantityReceived, FK→ReceivePo, FK→PurchaseOrderItem
        └── service/
            ├── UserService.java             # syncFromKeycloak + create (Keycloak Admin API)
            ├── tool/CreateTool.java         # stamp BaseModel fields จาก SecurityContextHolder
            ├── tool/UpdateTool.java
            ├── tool/DeleteTool.java
            ├── LookupStatusMasterService.java  # getByParentCode, findByCodeAndGroup, toResponse
            ├── SupplierService.java         # CRUD supplier
            ├── PurchaseOrderService.java    # create, receive (@Transactional: ReceivePo+items, stock+=, recalc status)
            ├── OrderService.java            # status ใช้ LookupStatus แทน confirmed boolean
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

Security ตอนนี้ใช้ OAuth2 Resource Server — ไม่มี `JwtAuthFilter` อีกต่อไป ต้อง mock `JwtDecoder` แทนเพื่อให้ `@WithMockUser` ทำงานได้:

```java
@MockitoBean JwtDecoder jwtDecoder;   // ป้องกัน Spring พยายาม fetch JWKS จาก Keycloak ตอน test
```

Security beans ที่ต้อง mock ใน controller test:

```java
@MockitoBean JwtDecoder jwtDecoder;
@MockitoBean UserService userService;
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
docker compose up -d    # start postgres + pgadmin + keycloak
docker compose down     # stop
```

| Service | URL | Credentials |
|---|---|---|
| PostgreSQL | `localhost:5432` | `shopping` / `shopping` |
| pgAdmin 4 | `http://localhost:5050` | `admin@shopping.com` / `admin` |
| Keycloak | `http://localhost:8180` | `admin` / `admin` |

PostgreSQL data: `./postgres/` (bind mount `/var/lib/postgresql`). PostgreSQL 18+ requires mounting at `/var/lib/postgresql` (ไม่ใช่ `/var/lib/postgresql/data`).

Keycloak data: `./keycloak/` — custom theme mount: `./keycloak-themes/shopping` → `/opt/keycloak/themes/shopping`

**application.yaml** (Keycloak + DB):
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/shopping
    username: shopping
    password: shopping
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/Shopping

keycloak:
  admin:
    url: http://localhost:8180
    realm: Shopping
    client-id: admin-cli
    username: admin
    password: admin
```
