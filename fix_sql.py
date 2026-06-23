import psycopg2
import re

with open('20_real_books_seed.sql', 'r', encoding='utf-8') as f:
    sql = f.read()

sql = re.sub(r", 'Paperback', \d+\);", ", 'Paperback');", sql)
sql = sql.replace("format, category_id", "format")

with open('20_real_books_seed.sql', 'w', encoding='utf-8') as f:
    f.write(sql)

conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()
cur.execute(sql)
print("Real books inserted successfully.")
conn.close()
