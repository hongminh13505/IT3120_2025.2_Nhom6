-- Fix: Chuyển cột status và payment_method từ PostgreSQL native ENUM sang VARCHAR
-- để Hibernate có thể đọc/ghi bình thường

-- 1. Chuyển cột status
ALTER TABLE orders 
  ALTER COLUMN status TYPE VARCHAR(20) USING status::text;

-- 2. Chuyển cột payment_method  
ALTER TABLE orders 
  ALTER COLUMN payment_method TYPE VARCHAR(20) USING payment_method::text;
