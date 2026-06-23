import urllib.parse
import psycopg2
import openpyxl
import re
import time
import random

books = [
    "To Kill a Mockingbird", "1984", "The Great Gatsby", 
    "Pride and Prejudice", "The Catcher in the Rye", "The Lord of the Rings",
    "The Hobbit", "Fahrenheit 451", "Moby Dick",
    "War and Peace", "Crime and Punishment", "The Odyssey",
    "Hamlet", "The Divine Comedy", "The Brothers Karamazov",
    "Anna Karenina", "One Hundred Years of Solitude", "The Iliad",
    "The Stranger", "Brave New World"
]

def make_slug(title):
    s = title.lower()
    s = re.sub(r'[^a-z0-9\s-]', '', s)
    s = re.sub(r'[\s-]+', '-', s)
    return s.strip('-')

sql_inserts = []
excel_data = []

# Fetch a valid category_id
conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
cur = conn.cursor()
cur.execute("SELECT id FROM categories LIMIT 1")
cat_row = cur.fetchone()
cat_id = cat_row[0] if cat_row else 1
conn.close()

timestamp_prefix = str(int(time.time()))[-6:]

for i, title in enumerate(books):
    cover_url = f"https://placehold.co/400x600/e2e8f0/1e293b.png?text={urllib.parse.quote(title)}"
    base_price = 150000 + (i * 10000)
    
    # Escape strings for SQL
    sql_title = title.replace("'", "''")
    sql_desc = "A classic masterpiece worth reading."
    slug = make_slug(title) + f"-{timestamp_prefix}-{i}"
    
    # Generate unique ISBN
    isbn = f"9781{timestamp_prefix}{i:04d}"
    
    sql = f"INSERT INTO books (title, slug, isbn, description, base_price, stock_quantity, cover_image_url, is_active, format) VALUES ('{sql_title}', '{slug}', '{isbn}', '{sql_desc}', {base_price}, 0, '{cover_url}', true, 'Hardcover');"
    sql_inserts.append(sql)
    
    excel_data.append((i+1, title, 1, 50000))

with open("20_english_books_seed.sql", "w", encoding="utf-8") as f:
    f.write("\n".join(sql_inserts))

print("SQL generated: 20_english_books_seed.sql")

wb = openpyxl.Workbook()
ws = wb.active
ws.title = "Nhập Kho"
ws.append(["STT", "Tên sách", "Số lượng", "Tổng giá trị"])
for row in excel_data:
    ws.append(row)
wb.save("import_inventory_english.xlsx")
print("Excel generated: import_inventory_english.xlsx")

# Execute SQL directly
conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()
with open("20_english_books_seed.sql", "r", encoding="utf-8") as f:
    sql = f.read()
cur.execute(sql)
print("English books inserted successfully.")
conn.close()
