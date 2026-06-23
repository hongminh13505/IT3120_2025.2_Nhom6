import urllib.parse
import urllib.request
import json
import psycopg2
import openpyxl
import re
import time

books = [
    "Dune",
    "Foundation",
    "Neuromancer",
    "Snow Crash",
    "The Left Hand of Darkness",
    "Hyperion",
    "Do Androids Dream of Electric Sheep",
    "The Martian Chronicles",
    "The Hitchhiker's Guide to the Galaxy",
    "Ender's Game",
    "Brave New World",
    "Fahrenheit 451",
    "The Time Machine",
    "I Robot",
    "Stranger in a Strange Land",
    "Ringworld",
    "The Forever War",
    "The Moon is a Harsh Mistress",
    "A Canticle for Leibowitz",
    "Solaris"
]

def make_slug(title):
    s = title.lower()
    s = re.sub(r'[^a-z0-9\s-]', '', s)
    s = re.sub(r'[\s-]+', '-', s)
    return s.strip('-')

def get_cover_url(title):
    try:
        url = "http://openlibrary.org/search.json?title=" + urllib.parse.quote(title) + "&limit=1"
        req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
        with urllib.request.urlopen(req) as response:
            data = json.loads(response.read().decode('utf-8'))
            if data.get('docs') and len(data['docs']) > 0:
                doc = data['docs'][0]
                if 'cover_i' in doc:
                    return f"https://covers.openlibrary.org/b/id/{doc['cover_i']}-L.jpg"
    except Exception as e:
        print(f"Error fetching {title}: {e}")
    return f"https://placehold.co/400x600/f59e0b/ffffff.png?text={urllib.parse.quote(title)}"

sql_inserts = []
excel_data = []

conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
cur = conn.cursor()
cur.execute("SELECT id FROM categories LIMIT 1")
cat_row = cur.fetchone()
cat_id = cat_row[0] if cat_row else 1
conn.close()

timestamp_prefix = str(int(time.time()))[-5:]

print("Fetching real covers from OpenLibrary...")
for i, title in enumerate(books):
    cover_url = get_cover_url(title)
    print(f"[{i+1}/20] {title} -> {cover_url}")
    time.sleep(1) # Be polite to the API
    
    base_price = 200000 + (i * 10000)
    
    sql_title = title.replace("'", "''")
    sql_desc = "A classic science fiction novel."
    slug = make_slug(title) + f"-{timestamp_prefix}-{i}"
    
    isbn = f"9788{timestamp_prefix}{i:05d}"
    
    sql = f"INSERT INTO books (title, slug, isbn, description, base_price, stock_quantity, cover_image_url, is_active, format) VALUES ('{sql_title}', '{slug}', '{isbn}', '{sql_desc}', {base_price}, 0, '{cover_url}', true, 'Paperback');"
    sql_inserts.append(sql)
    
    excel_data.append((i+1, title, 1, base_price - 50000))

with open("20_real_books_seed.sql", "w", encoding="utf-8") as f:
    f.write("\n".join(sql_inserts))
print("SQL generated: 20_real_books_seed.sql")

wb = openpyxl.Workbook()
ws = wb.active
ws.title = "Nhập Kho"
ws.append(["STT", "Tên sách", "Số lượng", "Tổng giá trị"])
for row in excel_data:
    ws.append(row)
wb.save("import_inventory_real.xlsx")
print("Excel generated: import_inventory_real.xlsx")

conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()
with open("20_real_books_seed.sql", "r", encoding="utf-8") as f:
    cur.execute(f.read())
conn.close()
print("Real books inserted successfully.")
