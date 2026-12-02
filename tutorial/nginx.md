# nginx — การติดตั้งและใช้งาน

nginx ทำหน้าที่เป็น entry point เดียวสำหรับทั้ง frontend และ backend แทน `ng serve` ในสภาพแวดล้อมที่ไม่ใช่ dev

---

## สถาปัตยกรรม

```
Browser
  │
  ▼
nginx :80
  ├── /auth/*  → proxy → Spring Boot :8080
  ├── /v1/*    → proxy → Spring Boot :8080
  └── /*       → serve → dist/store-shop/browser/
```

เมื่อ nginx เป็น entry point เดียว browser เห็น frontend และ API อยู่ origin เดียวกัน ทำให้ไม่มีปัญหา CORS

---

## การติดตั้ง (Windows)

เลือกวิธีใดวิธีหนึ่ง:

### Chocolatey (แนะนำ)

```powershell
choco install nginx
```

nginx จะอยู่ที่ `C:\ProgramData\chocolatey\lib\nginx\tools\nginx\`

### Scoop

```powershell
scoop install nginx
```

nginx จะอยู่ที่ `C:\Users\<user>\scoop\apps\nginx\current\`

### ดาวน์โหลดเอง

1. ไปที่ `nginx.org` → Download → nginx/Windows stable version
2. แตก zip ไปที่ `C:\nginx`
3. nginx จะอยู่ที่ `C:\nginx\nginx.exe`

---

## การตั้งค่า

config ของโปรเจกต์อยู่ที่ `nginx/nginx.conf` — **ไม่ต้อง copy เอง** `nginx.ps1 start` และ `nginx.ps1 reload` จะ copy ให้อัตโนมัติทุกครั้ง

> **หมายเหตุ:** `nginx/nginx.conf` มี absolute path ของ Angular dist อยู่ใน `root` directive — ถ้าย้ายโปรเจกต์ไปเครื่องอื่นต้องแก้ path นั้นด้วย

---

## `nginx.ps1` — script จัดการ nginx

script อยู่ที่ `nginx/nginx.ps1` รันจาก `nginx/` directory:

```powershell
.\nginx.ps1 start    # copy config แล้ว start nginx
.\nginx.ps1 stop     # kill ทุก nginx process ทันที
.\nginx.ps1 reload   # copy config แล้ว reload (ไม่ต้อง restart)
.\nginx.ps1 status   # แสดงสถานะ + path ของ exe และ config
.\nginx.ps1 log      # ดู nginx error log realtime (Ctrl+C เพื่อหยุด)
.\nginx.ps1 deploy   # ng build Angular
```

#### รายละเอียดแต่ละ command

**`start`** — ตรวจสอบว่า port 80 ว่าง, copy config, แล้ว start nginx ใน background

```
Config copied.
nginx status:
  nginx  : RUNNING (PID 12345, port 80)
```

**`stop`** — kill ทุก nginx process โดยตรง (master + worker) ด้วย `Stop-Process -Force`

```
  nginx  : STOPPED (PID 12345)
  nginx  : STOPPED (PID 12346)
```

nginx รันเป็น 2 process เสมอ — master process (จัดการ config และ lifecycle) และ worker process (รับ HTTP request จริง)

**`reload`** — copy config ใหม่แล้วส่ง `-s reload` ให้ nginx apply โดยไม่ต้อง restart เหมาะใช้หลังแก้ `nginx.conf`

**`status`** — แสดงสถานะโดยตรวจจาก port 80 และแสดง path ของ exe และ config ที่ใช้งาน

**`log`** — `Get-Content -Wait -Tail 50` บน `<nginx_dir>/logs/error.log`

**`deploy`** — รัน `npm run build` ใน `store-shop/` nginx อ่าน static files จาก disk โดยตรง ไม่ต้อง reload หลัง build

#### การ auto-detect nginx

script หา `nginx.exe` จาก path เหล่านี้ตามลำดับ:

```
W:\nginx-1.31.10\nginx.exe
<script_dir>\nginx.exe
C:\nginx\nginx.exe
C:\ProgramData\chocolatey\lib\nginx\tools\nginx\nginx.exe
%USERPROFILE%\scoop\apps\nginx\current\nginx.exe
```

ถ้าติดตั้ง nginx ที่ path อื่น ให้เพิ่มเข้าไปใน `Find-NginxExe` ใน `nginx.ps1`

---

## การ Start ระบบทั้งหมด

ลำดับการ start ที่ถูกต้อง:

```powershell
# 1. PostgreSQL (Docker)
docker compose up -d

# 2. Spring Boot backend
cd shopping
.\server.ps1 start

# 3. nginx (หลัง backend พร้อมแล้ว)
cd ..\nginx
.\nginx.ps1 start

# เปิด browser
Start-Process "http://localhost"
```

---

## โครงสร้างไฟล์ที่เกี่ยวข้อง

```
shopping/                          # root ของ project
├── nginx/
│   ├── nginx.conf                 # nginx config ของโปรเจกต์
│   └── nginx.ps1                  # script จัดการ nginx
└── store-shop/
    └── dist/
        └── store-shop/
            └── browser/
                ├── index.csr.html  # entry point (ไม่ใช่ index.html)
                ├── main.js
                └── styles.css
```

---

## Troubleshooting

**Port 80 ถูกใช้งานอยู่แล้ว**

```powershell
Get-NetTCPConnection -LocalPort 80 -ErrorAction SilentlyContinue |
    Select-Object -Property LocalPort, OwningProcess |
    ForEach-Object { Get-Process -Id $_.OwningProcess }
```

**nginx start แล้วแต่เปิดเว็บไม่ได้**

```powershell
# ตรวจ config syntax
W:\nginx-1.31.10\nginx.exe -t

# ดู error log
.\nginx.ps1 log
```

**API ตอบ 502 Bad Gateway**

แสดงว่า nginx เชื่อมต่อ backend ไม่ได้ — ตรวจสอบว่า Spring Boot รันอยู่:

```powershell
cd shopping
.\server.ps1 status
```

**หน้าเว็บขึ้น 404 ที่ทุก route**

สาเหตุมักเกิดจาก nginx ไม่เจอ `index.csr.html` — ตรวจสอบว่า `root` path ใน `nginx.conf` ตรงกับ path จริงของ dist
