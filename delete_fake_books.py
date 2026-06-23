import psycopg2

conn = psycopg2.connect(dbname='fahasa_db', user='postgres', password='ancutkhong1235', host='localhost', port='5432')
conn.autocommit = True
cur = conn.cursor()

# Get all books with placehold.co cover
cur.execute("SELECT id FROM books WHERE cover_image_url LIKE '%placehold.co%';")
rows = cur.fetchall()
book_ids = [r[0] for r in rows]

if not book_ids:
    print("No fake books found.")
else:
    ids_str = tuple(book_ids)
    if len(book_ids) == 1:
        ids_str = f"({book_ids[0]})"
        
    print(f"Deleting {len(book_ids)} fake books (orange/gray placehold.co covers)...")
    
    # Delete from related tables first
    cur.execute(f"DELETE FROM stock_lots WHERE book_id IN {ids_str};")
    cur.execute(f"DELETE FROM order_items WHERE book_id IN {ids_str};")
    cur.execute(f"DELETE FROM cart_items WHERE book_id IN {ids_str};")
    cur.execute(f"DELETE FROM book_categories WHERE book_id IN {ids_str};")
    cur.execute(f"DELETE FROM book_authors WHERE book_id IN {ids_str};")
    
    # Delete the books
    cur.execute(f"DELETE FROM books WHERE id IN {ids_str};")
    
    print("Deleted successfully!")

conn.close()
