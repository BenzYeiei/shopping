# Image Storage & URL ID

## Image

### แนวคิด
เก็บรูปภาพในฐานข้อมูล PostgreSQL โดยตรงเป็น binary data (`BYTEA`) แทนการเก็บไฟล์บน filesystem

### โครงสร้าง

```
model/image/Image.java          — Entity (filename, contentType, data, width, height)
jpa/ImageRepository.java        — JpaRepository<Image, Long>
dto/response/ImageResponse.java — id, filename, contentType, width, height, url
service/ImageService.java       — upload (resize + save), readAll, readOne
api/ImageController.java        — REST endpoints
```

### Flow การ Upload

```
Client → POST /v1/images (multipart/form-data)
       → ImageService.upload()
           → Thumbnailator resize (ถ้าเกิน 1920×1080)
           → บันทึก byte[] ลง DB
       → return ImageResponse { id, url: "/v1/images/{id}", ... }
```

### Auto Resize

ใช้ **Thumbnailator 0.4.20** — ถ้ารูปกว้างหรือสูงเกิน HD (1920×1080) จะ scale down โดยรักษา aspect ratio

```java
double ratio = Math.min((double) MAX_WIDTH / w, (double) MAX_HEIGHT / h);
Thumbnails.of(original).size(newW, newH).outputFormat(format).toOutputStream(out);
```

### Serve รูป

```
GET /v1/images/{id}
→ ดึง byte[] จาก DB
→ return ResponseEntity<byte[]> พร้อม Content-Type ที่ถูกต้อง
```

endpoint นี้เป็น public (ไม่ต้อง auth) — กำหนดใน `SecurityConfig`:

```java
.requestMatchers(HttpMethod.GET, "/v1/images/**").permitAll()
```

### Config

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 20MB
      max-request-size: 20MB
```

---

## URL ID (YouTube-style)

### แนวคิด
แทนที่จะใช้ numeric ID (`/products/1`) ใน URL ใช้ random string สั้น 11 ตัวอักษรแทน (`/products/aBcD3fGhIjK`) เพื่อไม่เปิดเผยลำดับ record ใน database

### โครงสร้าง

เพิ่ม column `code VARCHAR(11) UNIQUE NOT NULL` ใน `products` table

```java
@Column(name = "code", unique = true, nullable = false, length = 11)
private String code;
```

### Code Generator

```java
private static final String CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-";
private static final int CODE_LENGTH = 11;
private static final SecureRandom RANDOM = new SecureRandom();

private String generateCode() {
    String code;
    do {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        code = sb.toString();
    } while (productRepository.existsByCode(code));  // ป้องกัน collision
    return code;
}
```

- ใช้ `SecureRandom` แทน `Random` เพื่อความสุ่มที่ดีกว่า
- loop ตรวจ collision (โอกาสเกิดต่ำมาก แต่ป้องกันไว้)

### API

```
GET /v1/products/{code}   — รับ String แทน Long
```

### Migration Script

ไฟล์: `sql/V1__add_product_code.sql`

```sql
ALTER TABLE products ADD COLUMN code VARCHAR(11);
UPDATE products SET code = 'aBcD3fGhIjK' WHERE id = 1;
ALTER TABLE products ALTER COLUMN code SET NOT NULL;
ALTER TABLE products ADD CONSTRAINT uq_products_code UNIQUE (code);
```

> ต้องรัน script ก่อน restart backend เสมอ เพราะ Hibernate (`ddl-auto: update`) จะไม่ set NOT NULL ให้ถ้า column มีข้อมูลอยู่แล้ว

### Frontend

URL เปลี่ยนจาก `/products/1` → `/products/aBcD3fGhIjK`

```typescript
// home.html
[routerLink]="['/products', product.code]"

// product-detail.ts
const code = this.route.snapshot.paramMap.get('code') ?? '';
this.productService.getOne(code).subscribe(...)

// app.routes.ts
path: 'products/:code'
```
