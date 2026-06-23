import psycopg2

conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()

# 1. Convert columns from native ENUM to VARCHAR
print("Converting status column to VARCHAR...")
cur.execute("ALTER TABLE orders ALTER COLUMN status TYPE VARCHAR(20) USING status::text")
print("Done!")

print("Converting payment_method column to VARCHAR...")
cur.execute("ALTER TABLE orders ALTER COLUMN payment_method TYPE VARCHAR(20) USING payment_method::text")
print("Done!")

# 2. Verify the fix
print("\n=== Verify column types after fix ===")
cur.execute("SELECT column_name, data_type, udt_name FROM information_schema.columns WHERE table_name = 'orders' AND column_name IN ('status', 'payment_method')")
for r in cur.fetchall():
    print(r)

# 3. Now re-run the seed
print("\n=== Re-inserting order data ===")
with open('orders_seed.sql', 'r', encoding='utf-8') as f:
    sql = f.read()
cur.execute(sql)
print("Seed executed!")

# 4. Verify data
print("\n=== Sample data after fix ===")
cur.execute('SELECT id, status, payment_method FROM orders ORDER BY id LIMIT 10')
for r in cur.fetchall():
    print(r)

cur.execute('SELECT count(*) FROM orders')
print(f"\nTotal orders: {cur.fetchone()[0]}")

conn.close()
print("\nAll done! Refresh the browser now.")
