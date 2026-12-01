# Logging — โครงสร้างและการใช้งาน

Backend ใช้ **Logback** (ค่า default ของ Spring Boot) บันทึก log ลงไฟล์พร้อม rolling policy และรองรับการดู realtime ผ่าน `server.ps1` (Windows) และ `server.sh` (Linux)

---

## ทำไมถึงใช้แนวทางนี้

### ปัญหาของการรัน server แบบปกติ

เมื่อรัน `mvnw.cmd spring-boot:run` ตรง ๆ ใน terminal:

- **log แสดงใน terminal เท่านั้น** — ปิด terminal หรือ disconnect SSH แล้ว log หายไปพร้อมกัน
- **server หยุดทำงานทันที** เมื่อปิด terminal
- **ไม่มีประวัติย้อนหลัง** — ดูได้แค่ scroll ขึ้นใน terminal เดียวกัน
- **เปิด terminal ค้างไว้ตลอด** ทำให้ใช้งานไม่สะดวก

### ทำไมให้ Spring Boot เขียน log เอง (ไม่ใช้ redirect อย่างเดียว)

มีสองวิธีที่ log ลงไฟล์ได้:

| วิธี | ทำงานอย่างไร | ข้อเสีย |
|---|---|---|
| **OS redirect** (`> app.log 2>&1`) | Shell redirect stdout/stderr ของ process | ไม่มี rolling, log ไม่ถูก format, ไฟล์โตไม่จำกัด |
| **Spring Boot logging config** (วิธีที่เลือก) | Logback เขียนไฟล์โดยตรงพร้อม format | ต้องตั้งค่าใน yaml |

การให้ **Logback จัดการเอง** มีข้อดีคือ:
- format log สวยงามมี timestamp, level, thread, class ครบ
- rolling อัตโนมัติตามขนาดและวัน ไฟล์ไม่โตไม่จำกัด
- compress ไฟล์เก่าเป็น `.gz` ประหยัด disk
- ลบไฟล์เก่าเกิน 7 วันอัตโนมัติ

### ทำไมต้องมี `server.ps1` และ `server.sh`

Spring Boot ไม่มี built-in daemon mode ต้องจัดการ process เอง script ทั้งสองแก้ปัญหานี้โดยมี logic เดียวกัน แต่ใช้ tool ของแต่ละ OS:

- **start** — รัน server ใน background ไม่ block terminal
- **PID tracking** — บันทึก process ID ลงไฟล์ เพื่อให้ stop ถูก process
- **stop** — หยุด process อย่างถูกต้อง
- **log** — ดู log realtime โดยไม่ต้องเปิด terminal ค้างไว้ตั้งแต่ต้น

แยกเป็นสองไฟล์เพราะ Linux ใช้ bash ที่มีอยู่แล้วในระบบ ไม่ต้องติดตั้งเพิ่ม และแต่ละ OS มี API ต่างกัน (WMI vs kill signal)

---

## Config (`application.yaml`)

```yaml
logging:
  file:
    name: logs/app.log          # path สัมพัทธ์จาก working directory (shopping/)
  logback:
    rollingpolicy:
      max-file-size: 10MB       # rotate ไฟล์ใหม่เมื่อถึง 10MB
      max-history: 7            # เก็บไฟล์เก่าสูงสุด 7 ไฟล์ แล้วลบทิ้ง
  level:
    root: INFO                          # ทุก package ใช้ระดับ INFO
    com.kritsanas.shopping: DEBUG       # package ของโปรเจกต์ใช้ระดับ DEBUG
```

---

## ไฟล์ Log

```
shopping/
└── logs/
    ├── app.log              # log ปัจจุบัน (active)
    ├── app.log.2026-11-30.0.gz   # ไฟล์เก่าที่ถูก rotate (compressed)
    └── app.pid              # PID ของ process (สร้างโดย server.ps1 / server.sh)
```

> `logs/` สร้างอัตโนมัติตอน start server ไม่ต้องสร้างเอง

---

## ระดับ Log (Log Level)

| Level | ใช้กับ | ตัวอย่าง |
|---|---|---|
| `ERROR` | ข้อผิดพลาดร้ายแรง | Exception ที่ทำให้ request ล้มเหลว |
| `WARN` | สิ่งผิดปกติที่ยังทำงานต่อได้ | JWT ใกล้หมดอายุ, retry |
| `INFO` | เหตุการณ์สำคัญ | Server เริ่มต้น, request เข้า-ออก |
| `DEBUG` | ข้อมูลละเอียดสำหรับ dev | SQL query, ค่า parameter, flow ภายใน |

Package `com.kritsanas.shopping` ตั้งไว้ที่ `DEBUG` เพื่อให้เห็น flow ของโค้ดโปรเจกต์อย่างละเอียด ส่วน library อื่น (Spring, Hibernate) แสดงแค่ `INFO` เพื่อไม่ให้ log รก

---

## Rolling Policy

Spring Boot ใช้ **SizeAndTimeBasedRollingPolicy** โดย default:

- rotate ไฟล์ใหม่ทุกวัน **หรือ** เมื่อขนาดถึง 10MB
- ไฟล์เก่าถูก compress เป็น `.gz` อัตโนมัติ
- เก็บไว้สูงสุด 7 ไฟล์ ไฟล์ที่เก่ากว่านั้นถูกลบอัตโนมัติ

---

## การจัดการ Server

### Windows — `server.ps1`

```powershell
# ทำงานจาก shopping/ directory
.\server.ps1 start    # start server ใน background
.\server.ps1 stop     # stop server
.\server.ps1 status   # ตรวจสอบว่า server รันอยู่หรือเปล่า
.\server.ps1 log      # ดู log realtime (Ctrl+C เพื่อหยุดดู)
```

การทำงานภายใน:

```
start → Start-Process cmd.exe รัน mvnw.cmd ใน background → บันทึก PID
stop  → อ่าน PID → หยุด Java child process (WMI) → หยุด cmd.exe parent → ลบ PID file
log   → Get-Content -Wait -Tail 50
```

### Linux — `server.sh`

```bash
# ให้สิทธิ์ครั้งแรกครั้งเดียว
chmod +x server.sh

# ทำงานจาก shopping/ directory
./server.sh start    # start server ใน background
./server.sh stop     # stop server
./server.sh status   # ตรวจสอบว่า server รันอยู่หรือเปล่า
./server.sh log      # ดู log realtime (Ctrl+C เพื่อหยุดดู)
```

การทำงานภายใน:

```
start → nohup ./mvnw spring-boot:run > logs/app.log 2>&1 & → บันทึก PID
stop  → อ่าน PID → kill $pid (SIGTERM) → ลบ PID file
log   → tail -f -n 50 logs/app.log
```

### ความต่างระหว่างสอง OS

| | Windows (`server.ps1`) | Linux (`server.sh`) |
|---|---|---|
| Background | `Start-Process -WindowStyle Hidden` | `nohup ... &` |
| ตรวจสอบ process | `Get-Process -Id` | `kill -0 $pid` |
| หยุด process | WMI หา child + `Stop-Process` | `kill $pid` (SIGTERM) |
| ดู log realtime | `Get-Content -Wait` | `tail -f` |
| Maven wrapper | `mvnw.cmd` | `mvnw` |

---

## ดู Log แบบกรอง Keyword

**Windows (PowerShell):**

```powershell
# ดูเฉพาะ ERROR และ WARN
Get-Content -Path "logs\app.log" -Wait | Select-String "ERROR|WARN"

# ดูเฉพาะ log ที่เกี่ยวกับ auth
Get-Content -Path "logs\app.log" -Wait | Select-String "auth|jwt|JWT"

# ดู 100 บรรทัดล่าสุด (ไม่ realtime)
Get-Content -Path "logs\app.log" -Tail 100
```

**Linux (bash):**

```bash
# ดูเฉพาะ ERROR และ WARN
tail -f logs/app.log | grep -E "ERROR|WARN"

# ดูเฉพาะ log ที่เกี่ยวกับ auth
tail -f logs/app.log | grep -iE "auth|jwt"

# ดู 100 บรรทัดล่าสุด (ไม่ realtime)
tail -n 100 logs/app.log
```

---

## การเพิ่ม Log ในโค้ด Java

ใช้ Lombok `@Slf4j` เพื่อไม่ต้องประกาศ Logger เอง:

```java
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class UserService {

    public UserResponse create(UserRequest request) {
        log.debug("Creating user: {}", request.getUsername());
        // ...
        log.info("User created: id={}", saved.getId());
        return response;
    }
}
```

> `@Slf4j` สร้างตัวแปร `log` ให้อัตโนมัติ เทียบเท่ากับ `private static final Logger log = LoggerFactory.getLogger(UserService.class);`
