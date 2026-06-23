import psycopg2
conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
cur = conn.cursor()

print('=== ORDERS table columns ===')
cur.execute("SELECT column_name, data_type, udt_name FROM information_schema.columns WHERE table_name = 'orders' ORDER BY ordinal_position")
for r in cur.fetchall():
    print(r)

print()
print('=== TRANSACTIONS table columns ===')
cur.execute("SELECT column_name, data_type, udt_name FROM information_schema.columns WHERE table_name = 'transactions' ORDER BY ordinal_position")
for r in cur.fetchall():
    print(r)

print()
print('=== Sample order data ===')
cur.execute('SELECT id, status, payment_method FROM orders LIMIT 5')
for r in cur.fetchall():
    print(r)

print()
print('=== Total orders count ===')
cur.execute('SELECT count(*) FROM orders')
print(cur.fetchone())

print()
print('=== PostgreSQL ENUM types ===')
cur.execute("SELECT t.typname, e.enumlabel FROM pg_type t JOIN pg_enum e ON t.oid = e.enumtypid ORDER BY t.typname, e.enumsortorder")
for r in cur.fetchall():
    print(r)

conn.close()
