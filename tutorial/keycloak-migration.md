# Keycloak Full Migration Plan

> **สถานะ: Code migration เสร็จสมบูรณ์แล้ว** — เหลือเฉพาะ Keycloak Setup ผ่าน Admin UI

---

## สิ่งที่ Keycloak รับแทน

- JWT issuance — Keycloak ออก JWT เอง
- JWT validation — Spring Resource Server ตรวจ JWKS จาก Keycloak
- Login / Register / Logout / Token refresh — Keycloak endpoint
- Password hashing และ policy — Keycloak จัดการ (ไม่เก็บ password ใน app DB)
- Role management — Keycloak Realm Roles (ไม่มี roles table ใน app DB)
- User store — Keycloak native users
- Social login (Google, GitHub ฯลฯ) — Keycloak Identity Providers (config ใน UI ไม่แตะ code)

---

## สิ่งที่ตัดสินใจแล้ว

### User table — เก็บแบบ thin (Option B)

`createdBy` / `updatedBy` / `deletedBy` ใน BaseModel ยังเป็น `Long` FK ได้เหมือนเดิม โดยเก็บ User table ไว้สำหรับ reference เท่านั้น:

```
users table
─────────────────────────────
id          BIGINT (PK, auto)
keycloak_id VARCHAR (unique)   ← Keycloak's sub UUID
username    VARCHAR
email       VARCHAR
+ BaseModel fields (active_flag, created_date, ...)
```

- ไม่มี `password` — Keycloak จัดการ
- ไม่มี `role_id` FK — role อยู่ใน Keycloak JWT

### Role table — ลบทิ้ง

Role ย้ายไปอยู่ใน Keycloak Realm Roles ทั้งหมด — `Role` entity, `RoleRepository`, `RoleService`, `RoleController` ลบได้ทั้งหมด

### Role ใน JWT

Keycloak ใส่ roles ไว้ใน JWT claim `realm_access.roles` อัตโนมัติ:

```json
{
  "sub": "uuid-ของ-user",
  "preferred_username": "john",
  "realm_access": {
    "roles": ["ADMIN"]
  }
}
```

`KeycloakJwtConverter` แปลงให้ Spring Security อ่านได้เป็น `ROLE_ADMIN` เป็นต้น

### User Sync — `POST /auth/me`

เพราะ User record ใน app DB ต้องมีก่อน `CreateTool` ถึงจะ lookup ได้ ต้องสร้างอัตโนมัติตอน login ครั้งแรก:

```
Keycloak login สำเร็จ → Angular ได้ token
→ provideAppInitializer เรียก POST /auth/me (แนบ Bearer token)
→ Spring ดึง keycloakId + username + email จาก JWT
→ ถ้าไม่มีใน DB → INSERT user ใหม่
→ return { id, keycloakId, username, email }
```

`AuthController` ไม่ถูกลบ — rewrite เหลือแค่ `POST /auth/me` endpoint นี้

---

## สรุปสถานะไฟล์

### Backend — DONE ✓

| ไฟล์ | สถานะ |
|---|---|
| `config/JwtAuthFilter.java` | DONE ✓ ลบแล้ว |
| `config/JwtProperties.java` | DONE ✓ ลบแล้ว |
| `config/PasswordEncoderConfig.java` | DONE ✓ ลบแล้ว |
| `service/JwtService.java` | DONE ✓ ลบแล้ว |
| `config/DataInitializer.java` | DONE ✓ ลบแล้ว |
| `model/role/Role.java` + Role* | DONE ✓ ลบแล้ว |
| `dto/request/LoginRequest.java` | DONE ✓ ลบแล้ว |
| `dto/response/LoginResponse.java` | DONE ✓ ลบแล้ว |
| `dto/response/RoleResponse.java` | DONE ✓ ลบแล้ว |
| `api/AuthController.java` | DONE ✓ rewrite → `POST /auth/me` เท่านั้น |
| `config/SecurityConfig.java` | DONE ✓ rewrite ใช้ `oauth2ResourceServer` |
| `service/UserService.java` | DONE ✓ slim down + เพิ่ม `syncFromKeycloak()` |
| `model/user/User.java` | DONE ✓ ลบ password/role เพิ่ม keycloakId |
| `jpa/UserRepository.java` | DONE ✓ เปลี่ยนเป็น `findByKeycloakId()` |
| `service/tool/CreateTool.java` | DONE ✓ lookup ด้วย keycloakId |
| `service/tool/UpdateTool.java` | DONE ✓ lookup ด้วย keycloakId |
| `service/tool/DeleteTool.java` | DONE ✓ lookup ด้วย keycloakId |
| `service/OrderService.java` | DONE ✓ `isCustomer()` ใช้ JWT authorities |
| `service/ProductService.java` | DONE ✓ `isAdmin()` ใช้ JWT authorities |
| `pom.xml` | DONE ✓ ลบ jjwt เพิ่ม oauth2-resource-server |
| `application.yaml` | DONE ✓ ลบ jwt section เพิ่ม issuer-uri |
| `docker-compose.yml` | DONE ✓ เพิ่ม Keycloak service |
| `config/KeycloakJwtConverter.java` | DONE ✓ สร้างใหม่ |

### Angular — DONE ✓

| ไฟล์ | สถานะ |
|---|---|
| `auth/keycloak.ts` | DONE ✓ สร้างใหม่ — Keycloak singleton |
| `auth/auth.service.ts` | DONE ✓ rewrite ใช้ Keycloak API |
| `auth/auth.interceptor.ts` | DONE ✓ rewrite ใช้ `keycloak.updateToken()` |
| `app.config.ts` | DONE ✓ `provideAppInitializer` init Keycloak + sync user |
| `auth/auth.guard.ts` | DONE ✓ ใช้ `keycloak.authenticated` |
| `auth/staff.guard.ts` | DONE ✓ ใช้ `keycloak.hasRealmRole()` |
| `auth/admin.guard.ts` | DONE ✓ ใช้ `keycloak.hasRealmRole()` |
| `auth/guest.guard.ts` | DONE ✓ ใช้ `keycloak.authenticated` |
| sign-in component | DONE ✓ เหลือแค่ปุ่ม Login |
| sign-up component | DONE ✓ เหลือแค่ปุ่ม Register |

---

## เหลือ — Keycloak Setup (ทำผ่าน Admin UI ครั้งเดียว)

เข้า `http://localhost:8180` หลัง `docker compose up keycloak`

- [ ] สร้าง Realm ชื่อ `shopping`
- [ ] สร้าง Realm Roles: `USER`, `ADMIN`, `CUSTOMER`
- [ ] สร้าง Client `shopping-angular`
  - Client type: OpenID Connect
  - Client authentication: Off (Public)
  - Authentication flow: Standard flow
  - Valid redirect URIs: `http://localhost:4200/*`
  - Valid post logout redirect URIs: `http://localhost:4200/*`
  - Web origins: `http://localhost:4200`
- [ ] สร้าง users และ assign roles
- [ ] (optional) ตั้ง Identity Provider สำหรับ social login
