import urllib.parse
import psycopg2
import openpyxl
import re

books = [
    "Đắc Nhân Tâm", "Nhà Giả Kim", "Tuổi Trẻ Đáng Giá Bao Nhiêu", 
    "Tôi Thấy Hoa Vàng Trên Cỏ Xanh", "Mắt Biếc", "Cây Cam Ngọt Của Tôi",
    "Không Gia Đình", "Hoàng Tử Bé", "Tội Ác Và Hình Phạt",
    "Ông Già Và Biển Cả", "Hai Số Phận", "Bố Già",
    "Cuốn Theo Chiều Gió", "Đồi Thỏ", "Chiến Binh Cầu Vồng",
    "Người Đua Diều", "Ngàn Mặt Trời Rực Rỡ", "Suối Nguồn",
    "Giết Con Chim Nhại", "Đọc Vị Bất Kỳ Ai"
]

def make_slug(title):
    s = title.lower()
    s = re.sub(r'[àáạảãâầấậẩẫăằắặẳẵ]', 'a', s)
    s = re.sub(r'[èéẹẻẽêềếệểễ]', 'e', s)
    s = re.sub(r'[ìíịỉĩ]', 'i', s)
    s = re.sub(r'[òóọỏõôồốộổỗơờớợởỡ]', 'o', s)
    s = re.sub(r'[ùúụủũưừứựửữ]', 'u', s)
    s = re.sub(r'[ỳýỵỷỹ]', 'y', s)
    s = re.sub(r'đ', 'd', s)
    s = re.sub(r'[^a-z0-9\s-]', '', s)
    s = re.sub(r'[\s-]+', '-', s)
    return s.strip('-')

sql_inserts = []
excel_data = []

# Assuming publisher_id 1 exists. We will use a subquery or just 1.
for i, title in enumerate(books):
    cover_url = f"https://placehold.co/400x600/e2e8f0/1e293b.png?text={urllib.parse.quote(title)}"
    base_price = 100000 + (i * 5000)
    
    # Escape strings for SQL
    sql_title = title.replace("'", "''")
    sql_desc = "Một tác phẩm kinh điển đáng đọc."
    slug = make_slug(title) + f"-{i+1000}"
    isbn = f"97800000{i+1000}"
    
    sql = f"INSERT INTO books (title, slug, isbn, description, base_price, stock_quantity, cover_image_url, is_active, format) VALUES ('{sql_title}', '{slug}', '{isbn}', '{sql_desc}', {base_price}, 0, '{cover_url}', true, 'Bìa mềm');"
    sql_inserts.append(sql)
    
    excel_data.append((i+1, title, 1, 40000))

with open("20_books_seed.sql", "w", encoding="utf-8") as f:
    f.write("\n".join(sql_inserts))

print("SQL generated: 20_books_seed.sql")

wb = openpyxl.Workbook()
ws = wb.active
ws.title = "Nhập Kho"
ws.append(["STT", "Tên sách", "Số lượng", "Tổng giá trị"])
for row in excel_data:
    ws.append(row)
wb.save("import_inventory.xlsx")
print("Excel generated: import_inventory.xlsx")

# Execute SQL directly
conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()
with open("20_books_seed.sql", "r", encoding="utf-8") as f:
    sql = f.read()
cur.execute(sql)
print("Books inserted successfully.")
conn.close()
