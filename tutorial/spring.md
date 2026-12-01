# Spring IoC & Dependency Injection

อธิบายกลไกที่ Spring ค้นหา สร้าง และเชื่อม object ต่าง ๆ เข้าหากัน โดยใช้โค้ดในโปรเจกต์นี้เป็นตัวอย่าง

---

## ภาพรวม

Spring ทำงานบนแนวคิด **IoC (Inversion of Control)** — แทนที่โค้ดจะ `new` object เองทุกที่ Spring เป็นคนสร้างและจัดการ object แทน แล้วส่งให้โค้ดใช้ผ่านกลไกที่เรียกว่า **Dependency Injection (DI)**

object ที่ Spring จัดการเรียกว่า **Bean** และถูกเก็บไว้ใน **ApplicationContext** ซึ่งทำหน้าที่เป็น "คลังกลาง" ของ Bean ทั้งหมดในแอป

---

## ขั้นที่ 1 — Component Scan

ทุกอย่างเริ่มจาก `ShoppingApplication.java`:

```java
@SpringBootApplication
public class ShoppingApplication {
    public static void main(String[] args) {
        SpringApplication.run(ShoppingApplication.class, args);
    }
}
```

`@SpringBootApplication` รวม `@ComponentScan` ไว้ด้วย สั่งให้ Spring **สแกนทุก class ใน package `com.kritsanas.shopping` และ subpackage ทั้งหมด** มองหา annotation เหล่านี้:

| Annotation | Spring ทำอะไร |
|---|---|
| `@Configuration` | อ่าน class นี้ว่ามี `@Bean` อะไรบ้าง |
| `@Component` | สร้าง Bean จาก class นี้เลย |
| `@Service` | เหมือน `@Component` แต่บอก role ว่าเป็น service layer |
| `@Repository` | เหมือน `@Component` แต่บอก role ว่าเป็น data layer |
| `@ConfigurationProperties` | ผูกค่าจาก `application.yaml` เข้า field ของ class |

---

## ขั้นที่ 2 — สร้าง Bean ใส่ใน ApplicationContext

เมื่อสแกนเจอ class ที่มี annotation ข้างต้น Spring จะ **สร้าง object ขึ้นมาหนึ่งชิ้น** และเก็บไว้ใน ApplicationContext โดยใช้ชื่อ class (camelCase) เป็น key

### `@Configuration` + `@Bean`

```java
// PasswordEncoderConfig.java
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

Spring เห็น `@Configuration` → เข้าไปอ่าน class → เจอ method ที่มี `@Bean` → เรียก method นั้น → เก็บ return value ไว้ใน context ชื่อ `"passwordEncoder"`

### `@Component` + `@ConfigurationProperties`

```java
// JwtProperties.java
@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {
    private String secret;
    private long expiration;
}
```

Spring เห็น `@Component` → สร้าง `JwtProperties` object → เห็น `@ConfigurationProperties(prefix = "jwt")` → อ่าน `application.yaml` หาค่าที่ขึ้นต้นด้วย `jwt.` → ใส่ค่าเข้า field โดยอัตโนมัติ:

```yaml
# application.yaml
jwt:
  secret: 404E635266556A586E...   → ใส่เข้า field secret
  expiration: 86400000            → ใส่เข้า field expiration
```

---

## ขั้นที่ 3 — Dependency Injection

เมื่อ Spring จะสร้าง Bean ที่ต้องการ Bean อื่น มันจะค้นหาใน ApplicationContext แล้ว inject เข้า constructor อัตโนมัติ

```java
// SecurityConfig.java
@Configuration
@RequiredArgsConstructor   // Lombok สร้าง constructor จาก final fields ให้
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;    // Spring หา Bean ชื่อ "jwtAuthFilter"
    private final UserService userService;         // Spring หา Bean ชื่อ "userService"
    private final PasswordEncoder passwordEncoder; // Spring หา Bean ชื่อ "passwordEncoder"
    ...
}
```

`@RequiredArgsConstractor` ของ Lombok สร้าง constructor ที่รับ parameter ครบทุก `final` field — Spring เห็น constructor นี้แล้วรู้ว่าต้องการ Bean อะไรบ้าง จึงไปดึงจาก context มา inject

```
ApplicationContext
    ├── "passwordEncoder"  → BCryptPasswordEncoder   ✓ inject เข้า SecurityConfig
    ├── "jwtAuthFilter"    → JwtAuthFilter            ✓ inject เข้า SecurityConfig
    ├── "userService"      → UserService              ✓ inject เข้า SecurityConfig
    └── "jwtProperties"    → JwtProperties            ✓ inject เข้า JwtService
```

### หลัง inject ครบ Spring เรียก `@Bean` method ต่อ

```java
// SecurityConfig.java
@Bean
public AuthenticationProvider authenticationProvider() {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userService);
    provider.setPasswordEncoder(passwordEncoder); // ← ใช้ Bean ที่ inject มาแล้ว
    return provider;
}

@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http
        .authenticationProvider(authenticationProvider()) // ← ใช้ Bean ข้างบน
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
        .build();
}
```

---

## ขั้นที่ 4 — ApplicationRunner

Bean พิเศษที่ implement `ApplicationRunner` จะถูกเรียกโดย Spring **หลังจาก context พร้อมแล้ว** (Bean ทั้งหมดถูกสร้างและ inject ครบ):

```java
// DataInitializer.java
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final RoleRepository roleRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (roleRepository.count() == 0) {
            roleRepository.save(Role.builder().name("USER")...build());
            roleRepository.save(Role.builder().name("ADMIN")...build());
        }
    }
}
```

ใช้สำหรับงานที่ต้องรันครั้งเดียวตอน startup เช่น seed ข้อมูลเริ่มต้น

---

## Startup Sequence ทั้งหมด

```
JVM start
    ↓
ShoppingApplication.main()
    ↓
Component Scan ทั้ง package com.kritsanas.shopping
    ↓
สร้าง Bean ตามลำดับ dependency (ใครถูกต้องการก่อนถูกสร้างก่อน)
    ├── PasswordEncoderConfig → BCryptPasswordEncoder
    ├── JwtProperties         → อ่าน yaml → ใส่ secret / expiration
    ├── JwtService            → inject JwtProperties
    ├── UserService           → inject UserRepository, PasswordEncoder
    ├── JwtAuthFilter         → inject JwtService, UserService
    └── SecurityConfig        → inject ทั้งหมด → สร้าง SecurityFilterChain
    ↓
DataInitializer.run()         → สร้าง default roles ถ้ายังไม่มี
    ↓
Server พร้อมรับ request
```

---

## กฎสำคัญ

**Circular Dependency** — ถ้า A ต้องการ B และ B ต้องการ A Spring จะ throw error ตอน startup เพราะไม่รู้จะสร้างอะไรก่อน ต้องแก้โดย refactor ให้แยก dependency ออกจากกัน

**Singleton by default** — Bean แต่ละชื่อมีแค่ชิ้นเดียวใน ApplicationContext ทุก class ที่ inject `PasswordEncoder` จะได้ **object เดียวกัน** ไม่ใช่ object ใหม่ทุกครั้ง
