# Unit Test Plan — v1

## ภาพรวม

ตอนนี้มีแค่ smoke test ทั้งสองฝั่ง (`contextLoads` / `app creation`) ยังไม่มี logic ใดถูกทดสอบจริง

---

## Backend (Java/Spring Boot)

เรียงตาม priority — ทดสอบจากล่างขึ้นบน (bottom-up)

### 1. Tool Services — `@ExtendWith(MockitoExtension)`

ส่วนนี้มี business logic ชัดเจน test ง่าย ทำก่อน

| Class | สิ่งที่ต้องทดสอบ |
|---|---|
| `CreateTool` | ต้องตั้ง `activeFlag=true`, `createdDate` ไม่ null, `createdBy` จาก SecurityContext |
| `UpdateTool` | ต้องตั้ง `updatedDate` ไม่ null, `updatedBy` จาก SecurityContext |
| `DeleteTool` | ต้องตั้ง `activeFlag=false`, `deleteFlag=true`, `deletedDate`, `deletedBy` |

> ทั้ง 3 ต้อง mock `SecurityContextHolder` + `UserRepository`

### 2. Repository — `@DataJpaTest`

ทดสอบ custom query กับ embedded DB (H2)

| Repository | Method ที่ต้อง test |
|---|---|
| `ProductRepository` | `findByCode()` — พบ / ไม่พบ |
| `ProductRepository` | `existsByCode()` — true / false |

### 3. Service — `@ExtendWith(MockitoExtension)` + mock repository

เน้น `ProductService` ก่อนเพราะมี logic เยอะสุด

| Method | Test case |
|---|---|
| `readAll()` | return list ที่ map เป็น response ถูกต้อง |
| `readOne()` | พบ product — return response, ไม่พบ — throw exception |
| `create()` | เรียก `createTool.stamp()` และ `save()` |
| `update()` | เรียก `updateTool.stamp()` และ `save()`, ไม่พบ — throw |
| `delete()` | เรียก `deleteTool.stamp()` และ `save()`, ไม่พบ — throw |
| `setActive()` | ตั้ง `activeFlag` ตามค่าที่ส่ง, เรียก `updateTool.stamp()` |
| `generateCode()` | (indirect) ถ้า code ซ้ำต้อง generate ใหม่ |

### 4. Controller — `@WebMvcTest` + MockMvc

ทดสอบ HTTP layer โดย mock service ทั้งหมด

| Endpoint | Test case |
|---|---|
| `GET /v1/products` | 200 + body เป็น array |
| `GET /v1/products/{code}` | 200 พบ / 404 ไม่พบ |
| `POST /v1/products` | 201, 401 ถ้าไม่ auth |
| `PUT /v1/products/{id}` | 204, 404 ไม่พบ |
| `PATCH /v1/products/{id}/active` | 204 ด้วย `true`/`false` |
| `DELETE /v1/products/{id}` | 204 |

> ต้องแนบ JWT token ใน header หรือ mock Security context

---

## Frontend (Angular)

### 1. Services — `HttpTestingController`

| Service | Test case |
|---|---|
| `AuthService.isAdmin()` | roleId=2 → true, อื่น → false |
| `AuthService.login()` | เรียก POST, save token+roleId ใน localStorage |
| `AuthService.logout()` | clear localStorage |
| `ProductService.getAll()` | เรียก GET `/v1/products` |
| `ProductService.setActive()` | เรียก PATCH `/v1/products/{id}/active` ด้วย body ถูกต้อง |

### 2. Guards

| Guard | Test case |
|---|---|
| `AuthGuard` | มี token → pass, ไม่มี → redirect `/sign-in` |
| `GuestGuard` | ไม่มี token → pass, มี token → redirect `/` |

### 3. Interceptor

`AuthInterceptor` — request ต้องมี `Authorization: Bearer <token>` header เมื่อ login อยู่

### 4. Components — `TestBed`

| Component | Test case |
|---|---|
| `ProductDetailComponent` | ปุ่ม Disable/Enable ไม่แสดงถ้าไม่ใช่ admin |
| `ProductDetailComponent` | กดปุ่ม → `showConfirmModal = true` |
| `ProductDetailComponent` | กด Cancel → modal ปิด ไม่เรียก service |
| `ProductDetailComponent` | กด Confirm → เรียก `setActive()` |

---

## ลำดับที่แนะนำ

```
1. Tool Services   (ง่ายสุด, isolated)
2. ProductRepository   (@DataJpaTest)
3. ProductService   (mock tool + repo)
4. ProductController   (@WebMvcTest)
5. Angular Services
6. Angular Guards + Interceptor
7. Angular Components
```
