
# rule
- class ของไฟล์ model ต้อง extends BaseModel(model/common/BaseModel.java)
- model ต้องมี annotation @Entity และ @Table(name = "{table_name}")
- jpa ต้อง extends JpaRepository<{Entity}, Long>

# create file
- model
- request
- response
- jpa
- service (ในไฟล์ service สร้าง method create, update, delete(activeFlag = false), read all, read one)
- api (ใช้ @RestController, @RequestMapping("/{path}"), @RequiredArgsConstructor และผูก method ดังนี้)
  - @GetMapping → readAll
  - @GetMapping("/{id}") → readOne
  - @PostMapping → create (@ResponseStatus CREATED)
  - @PutMapping("/{id}") → update (@ResponseStatus NO_CONTENT)
  - @DeleteMapping("/{id}") → delete (@ResponseStatus NO_CONTENT)

# master
ใส่ค่า true หรือ false เท่านั้น
- false

# skip
ดูค่าจาก # master
- ถ้า false = สร้างทุกอย่างตาม create file ปกติ
- ถ้า true = ข้ามสิ่งต่อไปนี้
  - ไฟล์ request
  - method create, update, delete ใน service
  - @PostMapping, @PutMapping, @DeleteMapping ใน api

# table name
- orders

# model name
- Order

# column name
- code: String (gen เมื่อสร้าง เหมือน Product)
- totalAmount: BigDecimal
- totalQuantity: Integer

# relation
รูปแบบ: {annotation} {Type} {fieldName} → {target_table}
- @ManyToOne User user → users
- @OneToMany List<OrderDetail> items → order_details

# api path
- /v1/orders
