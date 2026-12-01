# Authentication — สรุปโครงสร้างและการทำงาน

โปรเจกต์นี้ใช้ **JWT (JSON Web Token)** ร่วมกับ **Spring Security** สำหรับการยืนยันตัวตน โดยเป็น Stateless authentication (ไม่ใช้ Session/Cookie)

---

## ภาพรวม Flow

```
1. Register  →  POST /v1/users          (public)
2. Login     →  POST /auth/login        (public)  →  ได้รับ JWT token
3. ใช้งาน API  →  Header: Authorization: Bearer <token>  →  JwtAuthFilter ตรวจสอบ
```

---

## โครงสร้างไฟล์ที่เกี่ยวข้อง

```
shopping/src/main/java/com/kritsanas/shopping/
├── config/
│   ├── SecurityConfig.java          # กำหนดกฎ Security ทั้งหมด
│   ├── JwtAuthFilter.java           # Filter ตรวจสอบ JWT ทุก request
│   ├── JwtProperties.java           # โหลดค่า jwt.secret / jwt.expiration จาก yaml
│   └── PasswordEncoderConfig.java   # Bean BCryptPasswordEncoder
├── service/
│   ├── JwtService.java              # สร้าง / ตรวจสอบ / แกะ JWT
│   └── UserService.java             # UserDetailsService + CRUD user
├── controller/
│   ├── AuthController.java          # POST /auth/login
│   └── UserController.java          # POST /v1/users (register) + CRUD
├── model/
│   ├── user/User.java               # Entity ผู้ใช้
│   └── role/Role.java               # Entity บทบาท
├── dto/
│   ├── LoginRequest.java            # { username, password }
│   ├── LoginResponse.java           # { token }
│   ├── UserRequest.java             # { username, password, email, roleId }
│   └── UserResponse.java            # { id, username, email, roleResponse }
└── repository/
    └── UserRepository.java          # findByUsername()
```

---

## การทำงานทีละขั้น

### 1. สมัครสมาชิก (Register)

- **Endpoint:** `POST /v1/users`
- **เปิดให้ทุกคนเข้าได้** (ไม่ต้องมี token)
- รับ `UserRequest` → `UserService.create()` เข้ารหัส password ด้วย BCrypt → บันทึกลง DB

### 2. เข้าสู่ระบบ (Login)

- **Endpoint:** `POST /auth/login`
- รับ `LoginRequest` (username, password)
- ส่งให้ `AuthenticationManager` ตรวจสอบ credential กับ DB
- ถ้าถูกต้อง → `JwtService.generateToken()` สร้าง JWT อายุ 24 ชั่วโมง
- ส่ง `LoginResponse { token }` กลับไปให้ client
- ถ้าผิดพลาด → HTTP 401 Unauthorized

### 3. ตรวจสอบ JWT ทุก Request (JwtAuthFilter)

```
Request มาถึง
    ↓
อ่าน Header: Authorization: Bearer <token>
    ↓
แกะ username จาก token (JwtService.extractUsername)
    ↓
โหลด UserDetails จาก DB (UserService.loadUserByUsername)
    ↓
ตรวจสอบ token ยังไม่หมดอายุ + username ตรงกัน
    ↓
Set SecurityContext → request ผ่านได้
```

### 4. กฎการเข้าถึง (SecurityConfig)

| Endpoint | สิทธิ์ |
|---|---|
| `POST /auth/**` | ทุกคน (ไม่ต้อง token) |
| `POST /v1/users` | ทุกคน (register) |
| ทุก endpoint อื่น | ต้องมี JWT token ที่ valid |

---

## JWT Token

**Library:** `io.jsonwebtoken (jjwt) 0.12.6`

| ส่วนประกอบ | ค่า |
|---|---|
| Subject | username |
| IssuedAt | เวลาสร้าง token |
| Expiration | +24 ชั่วโมง (86400000 ms) |
| Algorithm | HMAC-SHA256 |
| Secret | กำหนดใน `application.yaml` → `jwt.secret` |

**ค่า config (`application.yaml`):**
```yaml
jwt:
  secret: 404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
  expiration: 86400000
```

---

## User & Role

- **User** มี field: `username`, `password` (BCrypt), `email`, และ ManyToOne กับ `Role`
- **Role** มี field: `name`, `description`
- ทั้งคู่ extend `BaseModel` ซึ่งมี id, activeFlag, deleteFlag, และ audit fields (createdDate, updatedDate ฯลฯ)
- การลบใช้ **Soft Delete** โดย set `activeFlag = false`

**Default roles** (สร้างอัตโนมัติตอน startup โดย `DataInitializer`):
- `USER` — ผู้ใช้ทั่วไป
- `ADMIN` — ผู้ดูแลระบบ

---

## จุดที่ควรระวัง

1. `UserService.update()` บันทึก password เป็น plaintext — ควรเข้ารหัสด้วย BCrypt ก่อนบันทึก
2. ไม่มีระบบ refresh token — เมื่อ token หมดอายุ ผู้ใช้ต้อง login ใหม่
3. ไม่มี role-based access control บน endpoint (ทุก endpoint ที่ต้องการ auth ใช้แค่ตรวจว่ามี token หรือเปล่า ไม่ได้แยกสิทธิ์ตาม role)
