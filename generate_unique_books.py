import urllib.parse
import psycopg2
import openpyxl
import re
import time

books = [
    "The Quantum Alchemist's Paradox",
    "Echoes of the Cybernetic Dawn",
    "Beyond the Obsidian Event Horizon",
    "Chronicles of the Silicon Pharaohs",
    "The Whispering Algorithm",
    "Symphony of the Nebula Strings",
    "Shadows in the Data Core",
    "The Holographic Illusionist",
    "Legends of the Neon Samurai",
    "The Clockwork Leviathan",
    "Myths of the Binary Wastes",
    "The Midnight Programmer",
    "Serenade of the Solar Winds",
    "The Fractal Labyrinth",
    "Secrets of the Quantum Realm",
    "The AI Dream of Electric Sheep",
    "The Nano-Bot Journey",
    "Whispers of the Dark Matter",
    "The Codebreaker's Last Stand",
    "The Virtual Reality Architect"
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

timestamp_prefix = str(int(time.time()))[-5:]

for i, title in enumerate(books):
    # Using a different background color to make them easily distinguishable
    cover_url = f"https://placehold.co/400x600/f59e0b/ffffff.png?text={urllib.parse.quote(title)}"
    base_price = 250000 + (i * 10000)
    
    # Escape strings for SQL
    sql_title = title.replace("'", "''")
    sql_desc = "A brand new, completely unique sci-fi/tech masterpiece."
    slug = make_slug(title) + f"-{timestamp_prefix}-{i}"
    
    # Generate completely unique ISBN using the timestamp
    isbn = f"9789{timestamp_prefix}{i:05d}"
    
    sql = f"INSERT INTO books (title, slug, isbn, description, base_price, stock_quantity, cover_image_url, is_active, format) VALUES ('{sql_title}', '{slug}', '{isbn}', '{sql_desc}', {base_price}, 0, '{cover_url}', true, 'Hardcover');"
    sql_inserts.append(sql)
    
    # Excel data: STT, Tên sách, Số lượng (1), Tổng giá trị (giá nhập)
    excel_data.append((i+1, title, 1, base_price - 50000))

with open("20_unique_books_seed.sql", "w", encoding="utf-8") as f:
    f.write("\n".join(sql_inserts))

print("SQL generated: 20_unique_books_seed.sql")

wb = openpyxl.Workbook()
ws = wb.active
ws.title = "Nhập Kho"
ws.append(["STT", "Tên sách", "Số lượng", "Tổng giá trị"])
for row in excel_data:
    ws.append(row)
wb.save("import_inventory_unique.xlsx")
print("Excel generated: import_inventory_unique.xlsx")

# Execute SQL directly
conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()
with open("20_unique_books_seed.sql", "r", encoding="utf-8") as f:
    sql = f.read()
cur.execute(sql)
print("Unique books inserted successfully.")
conn.close()
