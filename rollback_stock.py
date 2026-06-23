import psycopg2

conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()

# Rollback exactly 10 existing books to have a random stock_quantity between 10 and 500
sql = """
UPDATE books 
SET stock_quantity = floor(random() * (500 - 10 + 1) + 10)::int 
WHERE id IN (
    SELECT id FROM books 
    ORDER BY id ASC 
    LIMIT 10
);
"""
cur.execute(sql)
print("Rollback thanh cong. Tra ton kho 10 cuon sach ve ngau nhien tu 10 den 500.")

conn.close()
