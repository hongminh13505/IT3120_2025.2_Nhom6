import psycopg2

conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()

# Update exactly 10 existing books to have stock_quantity = 1
sql = """
UPDATE books 
SET stock_quantity = 1 
WHERE id IN (
    SELECT id FROM books 
    ORDER BY id ASC 
    LIMIT 10
);
"""
cur.execute(sql)
print("Đã cập nhật thành công 10 cuốn sách đầu tiên về số lượng tồn kho = 1.")

# Fetch and print the updated books
cur.execute("SELECT id, title, stock_quantity FROM books ORDER BY id ASC LIMIT 10;")
print("\nDanh sách 10 sách vừa được cập nhật:")
for row in cur.fetchall():
    print(f"ID: {row[0]}, Title: {row[1]}, Stock: {row[2]}")

conn.close()
