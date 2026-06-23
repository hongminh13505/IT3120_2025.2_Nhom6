import psycopg2

sql = """
-- Create the new table
CREATE TABLE IF NOT EXISTS stock_lot_items (
    id BIGSERIAL PRIMARY KEY,
    stock_lot_id BIGINT NOT NULL,
    book_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    cost_price NUMERIC(12,2),
    FOREIGN KEY (stock_lot_id) REFERENCES stock_lots(id) ON DELETE CASCADE,
    FOREIGN KEY (book_id) REFERENCES books(id)
);

-- Migrate existing data
INSERT INTO stock_lot_items (stock_lot_id, book_id, quantity, cost_price)
SELECT id, book_id, quantity, cost_price 
FROM stock_lots 
WHERE id NOT IN (SELECT stock_lot_id FROM stock_lot_items);

-- Drop old columns safely
ALTER TABLE stock_lots DROP COLUMN IF EXISTS book_id;
ALTER TABLE stock_lots DROP COLUMN IF EXISTS quantity;
ALTER TABLE stock_lots DROP COLUMN IF EXISTS cost_price;
"""

conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()
try:
    cur.execute(sql)
    print("Database migration completed successfully.")
except Exception as e:
    print(f"Error during migration: {e}")
finally:
    conn.close()
