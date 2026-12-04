# Authentication — สรุปโครงสร้างและการทำงาน

โปรเจกต์นี้ใช้ **Keycloak 26** เป็น Identity Provider (IdP) ร่วมกับ **OAuth2 / OIDC** โดย Angular ทำ PKCE Authorization Code Flow และ Spring Boot ทำหน้าที่เป็น OAuth2 Resource Server ตรวจสอบ JWT ที่ออกโดย Keycloak

---

## ภาพรวม Flow

```
[Angular]  keycloak.init()
               │
               │ ไม่ได้ login
               ▼
        redirect → Keycloak Login Page (port 8180)
               │
               │ กรอก username/password
               ▼
        Keycloak ตรวจสอบ credential → ออก JWT (access token)
               │
               │ redirect กลับ Angular พร้อม authorization code (PKCE)
               ▼
[Angular]  แลก code → access token
               │
               │ POST /auth/me  (Bearer token)
               ▼
[Spring Boot]  ตรวจสอบ JWT ผ่าน JWKS → sync user ลง local DB
               │
               ▼
        แสดงหน้า Home
```

---

## โครงสร้างไฟล์ที่เกี่ยวข้อง

```
store-shop/src/app/
├── app.config.ts                    # provideAppInitializer: init Keycloak + POST /auth/me
├── auth/
│   ├── keycloak.ts                  # Keycloak instance (url, realm, clientId)
│   ├── auth.service.ts              # login / logout / changePassword / isAdmin / isSuperAdmin
│   ├── auth.interceptor.ts          # แนบ Bearer token; updateToken(30s) ก่อนทุก request
│   ├── auth.guard.ts                # ต้อง login แล้ว
│   ├── staff.guard.ts               # isAdmin() — role USER หรือ ADMIN
│   ├── admin.guard.ts               # isSuperAdmin() — role ADMIN เท่านั้น
│   └── guest.guard.ts               # ต้องไม่ได้ login

shopping/src/main/java/com/kritsanas/shopping/
├── config/
│   ├── SecurityConfig.java          # OAuth2 Resource Server + กฎ endpoint
│   └── KeycloakJwtConverter.java    # แปลง realm_access.roles → ROLE_* authorities
├── config/
│   └── KeycloakAdminProperties.java # @ConfigurationProperties prefix=keycloak.admin
├── api/
│   ├── AuthController.java          # POST /auth/me — sync Keycloak user → local DB
│   └── UserController.java          # POST /v1/users (ROLE_ADMIN) — สร้าง user ใน Keycloak
├── service/
│   └── UserService.java             # syncFromKeycloak() + create() ผ่าน Keycloak Admin API
└── model/user/User.java             # keycloakId (unique), username, email — ไม่มี password
```

---

## การทำงานทีละขั้น

### 1. Angular Bootstrap — Keycloak Init

`app.config.ts` ใช้ `provideAppInitializer` รัน async function ก่อน app bootstrap:

```typescript
provideAppInitializer(async () => {
  const platformId = inject(PLATFORM_ID);   // inject ทั้งหมดก่อน await แรก (NG0203)
  const http = inject(HttpClient);
  if (!isPlatformBrowser(platformId)) return;
  await keycloak.init({ pkceMethod: 'S256' });
  if (keycloak.authenticated) {
    await firstValueFrom(http.post('/auth/me', {}));  // sync user ลง DB
  }
})
```

> `inject()` ทุกตัวต้องเรียกก่อน `await` ตัวแรก — ถ้าเรียกหลัง await จะได้ error NG0203

### 2. Login / Logout / Change Password

```typescript
// auth.service.ts
login()           → keycloak.login()
logout()          → keycloak.logout({ redirectUri: origin })
changePassword()  → keycloak.login({ action: 'UPDATE_PASSWORD' })
```

`changePassword()` เปิด Keycloak Update Password page — ถ้า user กด Cancel จะ POST `cancel-aia=true` แล้ว redirect กลับ app โดยไม่เปลี่ยน password

### 3. แนบ Token ทุก Request (authInterceptor)

```typescript
// auth.interceptor.ts
return from(keycloak.updateToken(30)).pipe(   // refresh ถ้าเหลือน้อยกว่า 30s
  catchError(() => { keycloak.login(); return EMPTY; }),
  switchMap(() => next(req.clone({
    setHeaders: { Authorization: `Bearer ${keycloak.token}` },
  }))),
);
```

`catchError` ต้องอยู่ก่อน `switchMap` — ถ้าใส่หลัง จะดัก HTTP 401 จาก Spring Boot แล้วเรียก `keycloak.login()` วนไม่สิ้นสุด

### 4. Spring Boot ตรวจสอบ JWT

Spring Boot ไม่ได้ validate token เอง — ใช้ `spring-security-oauth2-resource-server` fetch JWKS จาก Keycloak อัตโนมัติ:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/Shopping
```

**KeycloakJwtConverter** แปลง claim `realm_access.roles` → `ROLE_*` authorities:

```java
Map<String, Object> realmAccess = jwt.getClaim("realm_access");
List<String> roles = (List<String>) realmAccess.get("roles");
// roles = ["USER", "offline_access", ...] → ROLE_USER, ROLE_offline_access, ...
```

### 5. Sync User ลง Local DB (POST /auth/me)

Keycloak เก็บ user ไว้ใน Keycloak DB — `users` table ในแอปเก็บแค่ reference:

```java
// AuthController.java
@PostMapping("/me")
public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
    return userService.syncFromKeycloak(
        jwt.getSubject(),                           // keycloakId (UUID)
        jwt.getClaimAsString("preferred_username"),
        jwt.getClaimAsString("email")
    );
}
```

`syncFromKeycloak()` → `findByKeycloakId()` ถ้าเจอ return เดิม ถ้าไม่เจอ insert ใหม่ (upsert)

### 6. สร้าง User ใหม่ (POST /v1/users)

เฉพาะ `ROLE_ADMIN` — สร้างใน Keycloak ก่อน แล้ว user จะ sync ลง local DB เองตอน login ครั้งแรก:

```
Admin กรอก form (create-user page)
    ↓
POST /v1/users  { username, email, temporaryPassword, roleName }
    ↓
UserService.create():
  1. getAdminToken()         — POST /realms/master/protocol/openid-connect/token
  2. createKeycloakUser()    — POST /admin/realms/Shopping/users
                               requiredActions: ["UPDATE_PASSWORD"]
  3. assignRole()            — GET /admin/realms/Shopping/roles/{roleName}
                               POST /admin/realms/Shopping/users/{id}/role-mappings/realm
```

User ที่สร้างใหม่จะต้องเปลี่ยน password ก่อน login สำเร็จ (`UPDATE_PASSWORD` required action)

---

## กฎการเข้าถึง (SecurityConfig)

| Endpoint | สิทธิ์ |
|---|---|
| `GET /v1/images/**` | public |
| `POST /auth/me` | authenticated (ทุก role) |
| `POST /v1/users` | `ROLE_ADMIN` เท่านั้น |
| ทุก endpoint อื่น | authenticated |

---

## Role System

Roles เป็น **Keycloak realm roles** — อยู่ใน JWT claim `realm_access.roles`

| Role | สิทธิ์ใน Angular | สิทธิ์ใน Spring Boot |
|---|---|---|
| `USER` | `isAdmin()` = true | `ROLE_USER` |
| `ADMIN` | `isAdmin()` + `isSuperAdmin()` = true | `ROLE_ADMIN` |
| `CUSTOMER` | ดูได้เฉพาะ home + product detail | — |

```typescript
isAdmin()      → keycloak.hasRealmRole('USER') || keycloak.hasRealmRole('ADMIN')
isSuperAdmin() → keycloak.hasRealmRole('ADMIN')
```

---

## Migration จาก JWT เดิม

ผู้ใช้ที่มีอยู่ใน PostgreSQL ถูก migrate เข้า Keycloak ด้วย `shopping/migrate-users.ps1`:

- import bcrypt hash โดยตรง → user login ด้วย password เดิมได้ทันที
- `requiredActions: []` → ไม่บังคับเปลี่ยน password และไม่ trigger VERIFY_PROFILE
- script filter `WHERE keycloak_id IS NULL` → idempotent, รันซ้ำได้ปลอดภัย
- หลัง login ครั้งแรก `POST /auth/me` จะ backfill `keycloak_id` ลงใน `users` table

---

## Custom Login Theme

Keycloak login page ใช้ FreeMarker template แทน default UI:

| ไฟล์ | หน้า |
|---|---|
| `keycloak-themes/shopping/login/login.ftl` | Sign in |
| `keycloak-themes/shopping/login/login-update-password.ftl` | Update password (required action + AIA) |

Theme mount ผ่าน Docker volume: `./keycloak-themes/shopping` → `/opt/keycloak/themes/shopping`

---

## Keycloak Config สรุป

| Item | ค่า |
|---|---|
| URL | `http://localhost:8180` |
| Realm | `Shopping` (capital S) |
| Client | `shopping-angular` (Public, PKCE) |
| Admin API | `keycloak.admin.*` ใน `application.yaml` |
| Client auth | `admin-cli` password grant (admin/admin) |
