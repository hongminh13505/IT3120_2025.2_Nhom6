import urllib.request
import json
import random
import re
import unicodedata

def slugify(value):
    """
    Normalizes string, converts to lowercase, removes non-alpha characters,
    and converts spaces to hyphens.
    """
    value = unicodedata.normalize('NFKD', value).encode('ascii', 'ignore').decode('ascii')
    value = re.sub(r'[^\w\s-]', '', value).strip().lower()
    value = re.sub(r'[-\s]+', '-', value)
    return value

publishers = [
    ('Penguin Books', 'penguin-books'),
    ('HarperCollins', 'harpercollins'),
    ('Simon & Schuster', 'simon-schuster'),
    ('Macmillan', 'macmillan'),
    ('Hachette Livre', 'hachette-livre'),
    ('Scholastic', 'scholastic'),
    ('Pearson', 'pearson'),
    ('Oxford University Press', 'oxford-up'),
    ('Bloomsbury', 'bloomsbury'),
    ('Vintage Books', 'vintage-books')
]

authors_db = {}
books_data = []

print("Fetching books from OpenLibrary API...")
try:
    # Fetching 400 fiction books that have covers
    url = "https://openlibrary.org/search.json?q=fiction&sort=editions&limit=600"
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
    response = urllib.request.urlopen(req)
    data = json.loads(response.read().decode('utf-8'))
    
    for doc in data.get('docs', []):
        if len(books_data) >= 400:
            break
            
        title = doc.get('title', '')
        if not title: continue
        
        author_name = doc.get('author_name', ['Unknown Author'])[0]
        cover_i = doc.get('cover_i')
        
        if not cover_i: continue # Only books with covers
        
        cover_url = f"https://covers.openlibrary.org/b/id/{cover_i}-L.jpg"
        isbn_list = doc.get('isbn', [])
        isbn = isbn_list[0] if isbn_list else f"978{random.randint(1000000000, 9999999999)}"
        isbn = isbn[:13] # truncate isbn if it's too long
        
        # SQL escape
        sql_title = title.replace("'", "''")
        sql_author = author_name.replace("'", "''")
        
        # generate slug
        slug = slugify(title)
        if not slug:
            slug = f"book-{random.randint(1000,9999)}"
            
        books_data.append({
            'title': sql_title,
            'slug': slug,
            'author': sql_author,
            'cover': cover_url,
            'isbn': isbn
        })
        
        if sql_author not in authors_db:
            authors_db[sql_author] = slugify(author_name)
            
except Exception as e:
    print("Error fetching data:", e)

print(f"Fetched {len(books_data)} books with covers.")

with open('books_seed.sql', 'w', encoding='utf-8') as f:
    f.write('-- ============================================================\n')
    f.write('-- REAL BOOKS SEED DATA - OpenLibrary API\n')
    f.write('-- ============================================================\n\n')
    
    f.write('DELETE FROM book_categories;\n')
    f.write('DELETE FROM book_authors;\n')
    f.write('DELETE FROM books;\n')
    f.write('DELETE FROM authors;\n')
    f.write('DELETE FROM publishers;\n\n')

    # Insert Publishers
    f.write('-- PUBLISHERS\n')
    f.write('INSERT INTO publishers (name, slug, logo_url) VALUES\n')
    pub_values = []
    for name, slug in publishers:
        pub_values.append(f"('{name}', '{slug}', 'https://placehold.co/120x60/ffffff/333?text={name.replace(' ', '+')}')")
    f.write(',\n'.join(pub_values) + '\nON CONFLICT (slug) DO NOTHING;\n\n')

    # Insert Authors
    f.write('-- AUTHORS\n')
    f.write('INSERT INTO authors (name, slug, bio) VALUES\n')
    auth_values = []
    for name, slug in authors_db.items():
        if not slug:
            slug = f"author-{random.randint(1000,9999)}"
        auth_values.append(f"('{name}', '{slug}', 'Famous author.')")
    if auth_values:
        f.write(',\n'.join(auth_values) + '\nON CONFLICT (slug) DO NOTHING;\n\n')

    # Generate Books
    f.write('-- BOOKS\n')
    f.write('INSERT INTO books (title, slug, isbn, base_price, sale_price, cover_image_url, description, stock_quantity, is_active, publication_date, publisher_id) VALUES\n')
    book_values = []
    used_slugs = set()
    
    for b in books_data:
        slug = b['slug']
        # Handle duplicate slugs
        original_slug = slug
        counter = 1
        while slug in used_slugs:
            slug = f"{original_slug}-{counter}"
            counter += 1
        used_slugs.add(slug)
        
        base_price = random.randint(10, 50) * 10000
        sale_price = int(base_price * random.uniform(0.7, 0.9))
        desc = f"A great book titled {b['title']}."
        stock = random.randint(10, 500)
        pub_idx = random.randint(1, len(publishers))
        pub_slug = publishers[pub_idx-1][1]
        
        val = f"('{b['title']}', '{slug}', '{b['isbn']}', {base_price}, {sale_price}, '{b['cover']}', '{desc}', {stock}, true, '2020-01-01', (SELECT id FROM publishers WHERE slug='{pub_slug}' LIMIT 1))"
        book_values.append(val)
        
    if book_values:
        f.write(',\n'.join(book_values) + '\nON CONFLICT (slug) DO NOTHING;\n\n')

    # Link Books to Authors and Categories
    f.write('-- LINK BOOKS TO AUTHORS AND CATEGORIES\n')
    f.write('''
DO $$ 
DECLARE 
    b_id INT;
    a_id INT;
    c_id INT;
    r RECORD;
BEGIN
    FOR r IN SELECT id FROM books LOOP
        -- Link to 1 random author
        SELECT id INTO a_id FROM authors ORDER BY random() LIMIT 1;
        INSERT INTO book_authors (book_id, author_id) VALUES (r.id, a_id) ON CONFLICT DO NOTHING;
        
        -- Link to 1-2 random categories
        SELECT id INTO c_id FROM categories ORDER BY random() LIMIT 1;
        IF c_id IS NOT NULL THEN
            INSERT INTO book_categories (book_id, category_id) VALUES (r.id, c_id) ON CONFLICT DO NOTHING;
        END IF;
        
        IF random() > 0.5 THEN
            SELECT id INTO c_id FROM categories ORDER BY random() LIMIT 1;
            IF c_id IS NOT NULL THEN
                INSERT INTO book_categories (book_id, category_id) VALUES (r.id, c_id) ON CONFLICT DO NOTHING;
            END IF;
        END IF;
    END LOOP;
END $$;
''')

print("SQL file 'books_seed.sql' generated successfully!")
