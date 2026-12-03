# Backend Unit Test

อธิบายวิธีเขียนและรัน unit test สำหรับ Spring Boot backend ในโปรเจกต์นี้ ตั้งแต่ test ธรรมดา, service layer, ไปจนถึง controller (API)

---

## ภาพรวม

Unit test ในโปรเจกต์นี้แบ่งเป็น 4 ชั้น ตามโครงสร้างของ backend:

```
Controller (API)      @WebMvcTest          — test HTTP route, status code, request/response body
Service               @ExtendWith(Mockito)  — test business logic, mock dependency
Repository            @DataJpaTest          — test custom query กับ H2 in-memory
Tool Services         @ExtendWith(Mockito)  — test audit stamping logic
```

แต่ละชั้นทดสอบเฉพาะส่วนของตัวเอง dependency ชั้นล่างถูก **mock** ทั้งหมด ไม่มีการต่อ database จริงหรือเรียก server จริง (ยกเว้น `@DataJpaTest` ที่ใช้ H2)

---

## วิธีสั่งรัน Test

รันทุก command จาก `shopping/` directory

### รัน test ทั้งหมด

```powershell
.\mvnw.cmd test
```

### รัน test file เดียว

```powershell
# Service test
.\mvnw.cmd test -Dtest=ProductServiceTest

# Repository test
.\mvnw.cmd test -Dtest=ProductRepositoryTest

# Controller test
.\mvnw.cmd test -Dtest=ProductControllerTest

# Tool test
.\mvnw.cmd test -Dtest=CreateToolTest
```

### รัน method เดียว

```powershell
# ชื่อ class # ชื่อ method
.\mvnw.cmd test -Dtest=ProductServiceTest#readAll_returnsEmptyList_whenNoProducts

# หลาย method พร้อมกัน (คั่นด้วย +)
.\mvnw.cmd test -Dtest=ProductServiceTest#readAll_returnsEmptyList_whenNoProducts+readOne_returnsResponse_whenFound
```

### รัน test หลายไฟล์พร้อมกัน

```powershell
.\mvnw.cmd test -Dtest="CreateToolTest,UpdateToolTest,DeleteToolTest"
```

### รัน clean แล้วค่อย test (แนะนำเมื่อเจอ error แปลกๆ)

```powershell
.\mvnw.cmd clean test
```

---

## อ่านผลลัพธ์

### ผ่านทั้งหมด

```
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

- **Tests run** — จำนวน test ที่รัน
- **Failures** — test รันจบแต่ assertion ไม่ผ่าน
- **Errors** — test throw exception ที่ไม่ได้คาดไว้ (เช่น NullPointer, context โหลดไม่ได้)
- **Skipped** — test ถูก skip (`@Disabled`)

### มี Failure

```
[ERROR] Tests run: 15, Failures: 2, Errors: 0, Skipped: 0 <<< FAILURE!
[ERROR] ProductServiceTest.readOne_returnsResponse_whenFound -- Time elapsed: 0.012 s <<< FAILURE!
[ERROR] Failures:
[ERROR]   ProductServiceTest.readOne_returnsResponse_whenFound:72
          expected: "TESTCODE123"
           but was: null
```

อ่านตรง `expected` กับ `but was` — บอกว่า assert อะไร ได้ค่าอะไรกลับมา

### มี Error

```
[ERROR] ProductControllerTest.readAll_returns200WithList -- Time elapsed: 0.070 s <<< ERROR!
jakarta.servlet.ServletException: Request processing failed: ...
```

Error มักเกิดจาก:
- context โหลดไม่สำเร็จ (ขาด mock bean)
- exception ที่ไม่ได้ handle ใน test
- mock ไม่ได้ configure ให้ทำงานถูกต้อง

### สรุปท้าย

```
[INFO] Tests run: 35, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time: 8.234 s
```

ดูตรง **Total time** — ถ้านานผิดปกติ แสดงว่า test บางตัวโหลด Spring context ที่หนักกว่าที่ควร

---

## โครงสร้าง Test File

ไฟล์ test อยู่ที่ `shopping/src/test/java/` ใช้ package เดียวกับ class ที่ต้องการทดสอบ:

```
src/
├── main/java/com/kritsanas/shopping/
│   ├── api/ProductController.java
│   ├── service/ProductService.java
│   ├── service/tool/CreateTool.java
│   └── jpa/ProductRepository.java
└── test/java/com/kritsanas/shopping/
    ├── api/ProductControllerTest.java       ← ทดสอบ ProductController
    ├── service/ProductServiceTest.java      ← ทดสอบ ProductService
    ├── service/tool/CreateToolTest.java     ← ทดสอบ CreateTool
    └── jpa/ProductRepositoryTest.java      ← ทดสอบ ProductRepository
```

### ชื่อ test method

ใช้รูปแบบ: `ชื่อMethod_ผลที่คาดหวัง_เงื่อนไข`

```java
void readOne_returnsResponse_whenFound()
void readOne_throwsException_whenNotFound()
void stamp_setsActiveFlagTrue_andAuditFields()
void existsByCode_returnsFalse_whenCodeNotFound()
```

---

## Layer 1 — Tool Services (ไม่มี Spring context)

**ไฟล์ตัวอย่าง:** `service/tool/CreateToolTest.java`

Tool (`CreateTool`, `UpdateTool`, `DeleteTool`) อ่าน username จาก `SecurityContextHolder` ทุก test ต้อง setup context ก่อน

```java
@ExtendWith(MockitoExtension.class)      // ใช้ Mockito ไม่โหลด Spring
class CreateToolTest {

    @Mock
    private UserRepository userRepository; // mock — ไม่ต่อ DB จริง

    @InjectMocks
    private CreateTool createTool;         // inject mock เข้าไปใน class ที่ทดสอบ

    @BeforeEach
    void setUp() {
        // ต้องตั้ง SecurityContext ทุก test เพราะ stamp() อ่าน username จากนี้
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("admin");
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext(); // ล้างทุกครั้ง ไม่งั้น test ถัดไปได้ค่าเก่า
    }

    @Test
    void stamp_setsActiveFlagTrueAndAuditFields() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        Product product = new Product();
        createTool.stamp(product);          // เรียก method ที่ต้องการทดสอบ

        assertThat(product.getActiveFlag()).isTrue();     // assert ผล
        assertThat(product.getCreatedDate()).isNotNull();
        assertThat(product.getCreatedBy()).isEqualTo(1L);
    }
}
```

**สิ่งที่ดูหลัง test เสร็จ:**
- `activeFlag`, `createdDate`, `createdBy` ถูก set ถูกต้องไหม
- กรณี user ไม่พบใน repo → `createdBy` ต้องเป็น null

---

## Layer 2 — Repository (ใช้ H2 in-memory)

**ไฟล์ตัวอย่าง:** `jpa/ProductRepositoryTest.java`

`@DataJpaTest` โหลดเฉพาะ JPA layer, สร้าง schema ด้วย H2, rollback ทุก test อัตโนมัติ

```java
@DataJpaTest                             // โหลด JPA + H2, ไม่โหลด Service/Controller
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager em;        // ใช้ persist ข้อมูลทดสอบ

    @Autowired
    private ProductRepository productRepository;

    @Test
    void findByCode_returnsProduct_whenCodeExists() {
        // Arrange — เตรียมข้อมูลลง DB
        Product product = new Product();
        product.setCode("TESTCODE123");
        em.persist(product);
        em.flush();                      // บังคับ flush ลง H2 ก่อน query

        // Act — เรียก method ที่ทดสอบ
        Optional<Product> result = productRepository.findByCode("TESTCODE123");

        // Assert — ตรวจผล
        assertThat(result).isPresent();
        assertThat(result.get().getCode()).isEqualTo("TESTCODE123");
    }

    @Test
    void findByCode_returnsEmpty_whenCodeNotFound() {
        Optional<Product> result = productRepository.findByCode("NOTEXIST123");
        assertThat(result).isEmpty();
    }
}
```

> **import ที่ถูกต้องสำหรับ Spring Boot 4.x:**
> ```java
> import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
> import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
> ```

### ทำไม `findByCode` ถึงเรียกได้ทั้งที่ไม่ได้เขียน implementation?

`ProductRepository` ประกาศแค่ interface:

```java
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByCode(String code);
    boolean existsByCode(String code);
}
```

Spring Data JPA **auto-generate implementation** จากชื่อ method อัตโนมัติ:
- `findBy` → SELECT
- `Code` → WHERE `code = ?`
- return `Optional<Product>` → ถ้าไม่เจอให้ return empty แทนที่จะ throw

ตอน runtime Spring สร้าง proxy object ที่ implement interface นี้ให้เอง จึง `@Autowired` เข้า test ได้

---

### `TestEntityManager` คืออะไร และทำไมไม่ใช้ `productRepository.save()`?

```
H2 (in-memory DB)
       ↑
  EntityManager  ←── JPA/Hibernate layer
       ↑
 TestEntityManager   ← wrapper ที่ Spring ให้มาสำหรับ test
```

`TestEntityManager` เป็น wrapper รอบ `EntityManager` — ใช้ **setup ข้อมูลก่อน test โดยตรง ไม่ผ่าน Repository**

```java
em.persist(product);  // เขียน Product ลง EntityManager (pending)
em.flush();           // บังคับ flush → SQL INSERT ลง H2 ทันที
```

เหตุผลที่ไม่ใช้ `productRepository.save()` เพื่อ insert:

> ถ้าใช้ `save()` เพื่อ setup แล้วเรียก `findByCode()` ทดสอบ — ถ้า `findByCode` พัง เราไม่รู้ว่าปัญหาอยู่ที่ `save` หรือ `findByCode` เอง

`TestEntityManager` ให้ bypass repository layer ได้เลย ทำให้ **แต่ละ test ทดสอบเฉพาะ method ของตัวเองจริงๆ**

---

### Transaction rollback อัตโนมัติ

ไม่ใช่ `TestEntityManager` ที่ล้างข้อมูล — เป็น **`@DataJpaTest` + `@Transactional`** ที่ทำงานร่วมกัน

`@DataJpaTest` เติม `@Transactional` ให้ทุก test method อัตโนมัติ หลังแต่ละ test เสร็จ Spring **rollback transaction** นั้นทิ้ง ข้อมูลที่ `em.persist()` ไปก็หายไปพร้อมกัน

```
test A: [ BEGIN TX → persist → flush → findByCode → assert → ROLLBACK ]
test B: [ BEGIN TX → (H2 ว่างเปล่า) → findByCode("NOTEXIST") → assert empty → ROLLBACK ]
```

`flush()` แค่บังคับส่ง SQL ลง H2 **ภายใน transaction เดิม** ไม่ใช่ commit — พอ rollback ข้อมูลก็หายหมด

ถ้าอยากให้ข้อมูลคงอยู่หลัง test (ซึ่งปกติไม่ควรทำ) ต้องใส่ `@Commit` บน test method นั้น แต่จะทำให้ test ขึ้นกับ order การรัน

---

**สิ่งที่ดูหลัง test เสร็จ:**
- custom query (`findByCode`, `existsByCode`) คืนค่าถูกต้องไหม
- กรณีไม่พบ → `Optional.empty()` ไม่ใช่ exception

---

## Layer 3 — Service (ไม่มี Spring context)

**ไฟล์ตัวอย่าง:** `service/ProductServiceTest.java`

Mock dependency ทั้งหมด ทดสอบ business logic ล้วนๆ

```java
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private CreateTool createTool;
    @Mock private UpdateTool updateTool;
    @Mock private DeleteTool deleteTool;

    @InjectMocks
    private ProductService productService;

    // --- test กรณีปกติ ---

    @Test
    void readAll_returnsMappedResponses() {
        Product p = new Product();
        p.setId(1L);
        p.setCode("ABCDE123456");
        p.setName("Widget");
        p.setActiveFlag(true);
        when(productRepository.findAll()).thenReturn(List.of(p));

        List<ProductResponse> result = productService.readAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCode()).isEqualTo("ABCDE123456");
        assertThat(result.get(0).getActiveFlag()).isTrue();
    }

    // --- test กรณี error ---

    @Test
    void readOne_throwsException_whenNotFound() {
        when(productRepository.findByCode("NOTEXIST123")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.readOne("NOTEXIST123"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("NOTEXIST123");
    }

    // --- test ว่า method ถูกเรียก ---

    @Test
    void create_stampsAndSavesProduct() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "Food")));
        when(productRepository.existsByCode(anyString())).thenReturn(false);

        productService.create(request("New Product", 1L));

        verify(createTool).stamp(any(Product.class));    // ตรวจว่า stamp ถูกเรียก
        verify(productRepository).save(any(Product.class)); // ตรวจว่า save ถูกเรียก
    }

    // --- test setActive ---

    @Test
    void setActive_disablesProduct() {
        Product p = new Product();
        p.setId(7L);
        p.setActiveFlag(true);
        when(productRepository.findById(7L)).thenReturn(Optional.of(p));

        productService.setActive(7L, false);

        assertThat(p.getActiveFlag()).isFalse();         // ค่าถูกเปลี่ยน
        verify(updateTool).stamp(p);                     // updateTool ถูกเรียก
        verify(productRepository).save(p);               // save ถูกเรียก
    }
}
```

**สิ่งที่ดูหลัง test เสร็จ:**
- ค่าที่ return ถูก map ถูกต้องไหม
- exception message มี context ที่ debug ได้ไหม
- `verify()` ยืนยันว่า dependency ถูกเรียกครบ

---

## Layer 4 — Controller / API

**ไฟล์ตัวอย่าง:** `api/ProductControllerTest.java`

`@WebMvcTest` โหลด Spring MVC layer อย่างเดียว ใช้ MockMvc ส่ง HTTP request จำลอง

```java
@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired MockMvc mockMvc;

    // mock service — ไม่โหลด ProductService จริง
    @MockitoBean ProductService productService;

    // security beans — ต้อง mock ทุกตัวเพราะ SecurityConfig ถูกโหลด
    @MockitoBean JwtAuthFilter jwtAuthFilter;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserService userService;
    @MockitoBean PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws Exception {
        // สำคัญมาก — mock filter ต้อง pass request ต่อ ไม่งั้น handler = null
        doAnswer(inv -> {
            inv.getArgument(2, FilterChain.class)
               .doFilter(inv.getArgument(0, ServletRequest.class),
                         inv.getArgument(1, ServletResponse.class));
            return null;
        }).when(jwtAuthFilter).doFilter(any(), any(), any());
    }

    // --- GET ---

    @Test
    @WithMockUser                         // จำลอง user ที่ login แล้ว
    void readAll_returns200WithList() throws Exception {
        when(productService.readAll()).thenReturn(List.of(
            ProductResponse.builder().id(1L).code("TESTCODE123").name("Widget").activeFlag(true).build()
        ));

        mockMvc.perform(get("/v1/products"))
                .andExpect(status().isOk())                          // HTTP status
                .andExpect(jsonPath("$.length()").value(1))          // ขนาด array
                .andExpect(jsonPath("$[0].code").value("TESTCODE123")) // field ใน JSON
                .andExpect(jsonPath("$[0].activeFlag").value(true));
    }

    // --- POST ---

    @Test
    @WithMockUser
    void create_returns201() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("New Product");
        request.setCategoryId(1L);

        mockMvc.perform(post("/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());                   // 201

        verify(productService).create(any(ProductRequest.class));  // service ถูกเรียก
    }

    // --- PATCH ---

    @Test
    @WithMockUser
    void setActive_disable_returns204() throws Exception {
        mockMvc.perform(patch("/v1/products/7/active")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("false"))
                .andExpect(status().isNoContent());                 // 204

        verify(productService).setActive(7L, false);
    }

    // --- Exception ---

    @Test
    @WithMockUser
    void readOne_propagatesException_whenNotFound() {
        when(productService.readOne("NOTEXIST123"))
                .thenThrow(new RuntimeException("Product not found: NOTEXIST123"));

        // RuntimeException จาก controller จะถูก wrap เป็น ServletException
        assertThatThrownBy(() -> mockMvc.perform(get("/v1/products/NOTEXIST123")))
                .isInstanceOf(jakarta.servlet.ServletException.class)
                .cause()
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("NOTEXIST123");
    }
}
```

> **import ที่ถูกต้องสำหรับ Spring Boot 4.x:**
> ```java
> import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
> import org.springframework.test.context.bean.override.mockito.MockitoBean;
> ```

**สิ่งที่ดูหลัง test เสร็จ:**
- HTTP status code ถูกต้องไหม (200 / 201 / 204 / 401)
- JSON response body มี field ถูกต้องไหม
- `verify()` ยืนยันว่า service ถูกเรียกด้วย argument ที่ถูก

---

## Assertion — อ่านผลด้วย AssertJ

โปรเจกต์นี้ใช้ **AssertJ** (`assertThat(...)`) ไม่ใช่ JUnit assert ดั้งเดิม

```java
// ค่า boolean
assertThat(product.getActiveFlag()).isTrue();
assertThat(product.getDeleteFlag()).isFalse();

// ค่า null / not null
assertThat(product.getCreatedDate()).isNotNull();
assertThat(product.getCreatedBy()).isNull();

// ค่าตรงๆ
assertThat(product.getId()).isEqualTo(1L);
assertThat(product.getName()).isEqualTo("Widget");

// ตัวเลข BigDecimal
assertThat(product.getPrice()).isEqualByComparingTo("99.00");

// Collection
assertThat(result).hasSize(3);
assertThat(result).isEmpty();

// Optional
assertThat(optional).isPresent();
assertThat(optional).isEmpty();

// Exception
assertThatThrownBy(() -> service.readOne("X"))
    .isInstanceOf(RuntimeException.class)
    .hasMessageContaining("X");
```

---

## Mock — Mockito

### @Mock และ @InjectMocks (ไม่มี Spring context)

```java
@Mock
private ProductRepository productRepository;  // สร้าง mock object

@InjectMocks
private ProductService productService;        // inject mock เข้าไปใน constructor
```

### @MockitoBean (ใช้กับ Spring context)

```java
@MockitoBean
ProductService productService;  // แทนที่ bean ใน Spring context ด้วย mock
```

> **Spring Boot 3.x ใช้ `@MockBean` → Spring Boot 4.x เปลี่ยนเป็น `@MockitoBean`**

### when / verify

```java
// กำหนดว่า mock จะคืนค่าอะไร
when(productRepository.findById(1L)).thenReturn(Optional.of(product));
when(productRepository.findAll()).thenReturn(List.of());

// กำหนดให้ throw exception
when(productRepository.findById(99L)).thenThrow(new RuntimeException("not found"));

// ตรวจว่า method ถูกเรียก
verify(productRepository).save(any(Product.class));
verify(createTool).stamp(any(Product.class));

// ตรวจว่าถูกเรียกกี่ครั้ง
verify(productRepository, times(1)).save(any());
verify(productRepository, atLeast(2)).existsByCode(anyString());
verify(productRepository, never()).delete(any());
```

---

## ปัญหาที่พบบ่อย

### handler = null ใน controller test

```
Handler:
     Type = null
Body = (empty)
```

สาเหตุ: `JwtAuthFilter` mock ไม่ได้เรียก `chain.doFilter()` ทำให้ request ไม่ถึง DispatcherServlet

แก้ไข: เพิ่ม `@BeforeEach` ที่ configure filter ให้ pass through (ดูตัวอย่าง Layer 4)

---

### No qualifying bean — context โหลดไม่ได้

```
UnsatisfiedDependencyException: No qualifying bean of type 'com.kritsanas.shopping.service.JwtService'
```

สาเหตุ: `@WebMvcTest` โหลด security beans ที่ต้องการ `JwtService` แต่ไม่มี mock

แก้ไข: เพิ่ม `@MockitoBean JwtService jwtService` ในไฟล์ test

---

### Cannot find symbol — import ผิด package

```
error: cannot find symbol
symbol: class DataJpaTest
```

สาเหตุ: Spring Boot 4.x ย้าย package ใหม่ทั้งหมด

แก้ไข: ดู package ที่ถูกใน `claude.md` หัวข้อ Unit Testing

---

### Status expected 204 but was 200 / JSON path empty

สาเหตุ: `excludeAutoConfiguration` กระทบ Jackson setup ทำให้ response body หาย

แก้ไข: อย่าใช้ `excludeAutoConfiguration` ใน controller test ให้ mock security beans แทน

---

---

# Angular Unit Test

Angular ในโปรเจกต์นี้ใช้ **Vitest** (ไม่ใช่ Karma/Jasmine) ผ่าน Angular CLI

---

## ภาพรวม

```
Service       TestBed + HttpClientTesting  — test HTTP call, data transform
Guard         TestBed.runInInjectionContext — test navigate / block
Interceptor   TestBed + HttpClientTesting  — test header, refresh, 401
Component     TestBed + fixture            — test UI, signal state
```

---

## วิธีสั่งรัน

รันทุก command จาก `store-shop/` directory

```bash
# รัน test ทั้งหมด (watch mode)
ng test

# รันครั้งเดียว ไม่ watch
ng test --watch=false

# รัน file เดียว
ng test --watch=false --include="**/auth.service.spec.ts"
```

---

## อ่านผลลัพธ์

### ผ่านทั้งหมด

```
Test Files  5 passed (5)
     Tests  34 passed (34)
  Duration  1.70s
```

### มี Failure

```
FAIL  src/app/auth/auth.service.spec.ts > AuthService > login
AssertionError: expected 'GET' to be 'POST'
```

อ่านตรง `expected` กับ `to be` — บอกว่า assert อะไร ได้ค่าอะไร

### มี Unhandled Error

```
Unhandled Rejection
Error: NG04002: Cannot match any routes. URL Segment: 'sign-in'
```

สาเหตุ: `router.navigate()` ถูกเรียกจริงแต่ไม่มี route นั้นใน test  
แก้ไข: `vi.spyOn(router, 'navigate').mockResolvedValue(true)` เพื่อ mock แทนการ navigate จริง

---

## โครงสร้าง Test File

```
store-shop/src/app/
├── app.spec.ts
├── auth/
│   ├── auth.service.spec.ts
│   ├── auth.guard.spec.ts
│   └── auth.interceptor.spec.ts
└── product/
    └── product.service.spec.ts
```

ชื่อ test method ใช้รูปแบบเดียวกับ backend: `ชื่อสิ่งที่ทดสอบ_ผลที่คาดหวัง_เงื่อนไข`

---

## Layer 1 — Service

**ไฟล์ตัวอย่าง:** `auth/auth.service.spec.ts`

```typescript
describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    localStorage.clear();
  });

  afterEach(() => {
    http.verify(); // ตรวจว่าไม่มี request ค้างอยู่
    localStorage.clear();
  });

  it('login ส่ง POST /auth/login พร้อม body', () => {
    service.login('admin', 'pass').subscribe();

    const req = http.expectOne('/auth/login'); // ดักจับ HTTP request
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ username: 'admin', password: 'pass' });

    req.flush({ token: 'abc', roleId: 2 }); // จำลอง response
  });

  it('isAdmin คืน true เมื่อ roleId = 2', () => {
    localStorage.setItem('roleId', '2');
    expect(service.isAdmin()).toBe(true);
  });
});
```

**`http.expectOne(url)`** — ดักจับ HTTP request ที่ส่งออก  
**`req.flush(data)`** — ส่ง response จำลองกลับมา  
**`http.verify()`** — ตรวจว่าไม่มี request ที่ไม่ได้ flush ค้างอยู่

---

## Layer 2 — Guard

Guard เป็น function (ไม่ใช่ class) ต้องใช้ **`TestBed.runInInjectionContext()`** เพื่อให้ `inject()` ภายใน guard ทำงานได้

**ไฟล์ตัวอย่าง:** `auth/auth.guard.spec.ts`

```typescript
describe('authGuard', () => {
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    router = TestBed.inject(Router);
    localStorage.clear();
  });

  it('คืน true เมื่อมี token', () => {
    localStorage.setItem('token', 'abc');
    const result = TestBed.runInInjectionContext(() => authGuard());
    expect(result).toBe(true);
  });

  it('คืน false และ navigate ไป /sign-in เมื่อไม่มี token', () => {
    const spy = vi.spyOn(router, 'navigate');
    const result = TestBed.runInInjectionContext(() => authGuard());
    expect(result).toBe(false);
    expect(spy).toHaveBeenCalledWith(['/sign-in']);
  });
});
```

---

## Layer 3 — Interceptor

Interceptor ต้องใส่ใน `withInterceptors([...])` ตอน setup เพื่อให้ทำงานจริงเมื่อ `HttpClient` ส่ง request

**ไฟล์ตัวอย่าง:** `auth/auth.interceptor.spec.ts`

```typescript
describe('authInterceptor', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let authService: AuthService;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
    authService = TestBed.inject(AuthService);
    router = TestBed.inject(Router);
    localStorage.clear();
  });

  // --- test เพิ่ม header ---
  it('เพิ่ม Authorization header เมื่อมี token', () => {
    localStorage.setItem('token', 'my-token');
    http.get('/v1/products').subscribe();

    const req = controller.expectOne('/v1/products');
    expect(req.request.headers.get('Authorization')).toBe('Bearer my-token');
    req.flush([]);
  });

  // --- test 401 ---
  it('navigate ไป /sign-in เมื่อได้ 401', () => {
    localStorage.setItem('token', makeToken(60 * 60 * 1000));
    vi.spyOn(authService, 'logoutDueToExpiry');
    const navSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    http.get('/v1/products').subscribe({ error: () => {} });
    controller.expectOne('/v1/products')
      .flush('Unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(navSpy).toHaveBeenCalledWith(['/sign-in']);
  });

  // --- test auto-refresh ---
  it('เรียก /auth/refresh เมื่อ token ใกล้หมด', () => {
    localStorage.setItem('token', makeToken(5 * 60 * 1000)); // เหลือ 5 นาที
    http.get('/v1/products').subscribe();

    // interceptor ส่ง /auth/refresh ก่อน
    controller.expectOne('/auth/refresh').flush({ token: 'new-token', roleId: 2 });

    // แล้วค่อยส่ง request เดิมด้วย token ใหม่
    const req = controller.expectOne('/v1/products');
    expect(req.request.headers.get('Authorization')).toBe('Bearer new-token');
    req.flush([]);
  });
});
```

**helper สร้าง JWT token จำลอง:**

```typescript
function makeToken(expOffsetMs: number): string {
  const exp = Math.floor((Date.now() + expOffsetMs) / 1000);
  const payload = btoa(JSON.stringify({ sub: 'user', exp }));
  return `header.${payload}.sig`;
}
```

`expOffsetMs` เป็น ms จากตอนนี้ — ค่าลบ = หมดอายุแล้ว, ค่าน้อย = ใกล้หมด

---

## Spy — Vitest

Angular ใช้ Vitest แทน Jasmine ดังนั้น spy syntax ต่างกัน:

```typescript
// สร้าง spy บน method ที่มีอยู่
const spy = vi.spyOn(router, 'navigate');

// spy + mock return value (ไม่เรียกฟังก์ชันจริง)
vi.spyOn(router, 'navigate').mockResolvedValue(true);  // คืน Promise<true>
vi.spyOn(service, 'isTokenExpiringSoon').mockReturnValue(true); // คืนค่าตรงๆ

// ตรวจว่าถูกเรียก
expect(spy).toHaveBeenCalled();
expect(spy).toHaveBeenCalledWith(['/sign-in']);
expect(spy).toHaveBeenCalledTimes(1);
```

> **ต่างจาก Jasmine:** `jasmine.createSpy()` → `vi.fn()` / `vi.spyOn()`  
> `spy.and.returnValue(x)` → `spy.mockReturnValue(x)`

---

## เทียบ Spring Boot vs Angular

| | Spring Boot | Angular |
|---|---|---|
| Test runner | JUnit 5 + Maven | Vitest + ng test |
| Setup | `@ExtendWith`, `@DataJpaTest`, `@WebMvcTest` | `TestBed.configureTestingModule()` |
| Mock HTTP | ไม่มี (Service test ไม่ต่อ HTTP ตรง) | `HttpTestingController` ดัก HTTP จริง |
| Spy | Mockito `when/verify` | `vi.spyOn()` |
| Assert | AssertJ `assertThat(...).isEqualTo(...)` | Vitest `expect(...).toBe(...)` |
| Guard test | ไม่มีแนวคิดเทียบ | `TestBed.runInInjectionContext(() => guard())` |
