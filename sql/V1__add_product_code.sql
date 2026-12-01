-- Add code column to products (YouTube-style random ID)
ALTER TABLE products ADD COLUMN code VARCHAR(11);

-- Set code for existing product(s) — update ค่า manually ถ้ามีหลายตัว
UPDATE products SET code = 'aBcD3fGhIjK' WHERE id = 1;

-- Make code NOT NULL and UNIQUE
ALTER TABLE products ALTER COLUMN code SET NOT NULL;
ALTER TABLE products ADD CONSTRAINT uq_products_code UNIQUE (code);
