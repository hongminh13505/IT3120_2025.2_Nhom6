import random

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

authors = [
    ('J.K. Rowling', 'jk-rowling'),
    ('Stephen King', 'stephen-king'),
    ('George R.R. Martin', 'george-rr-martin'),
    ('Agatha Christie', 'agatha-christie'),
    ('J.R.R. Tolkien', 'jrr-tolkien'),
    ('Dan Brown', 'dan-brown'),
    ('Paulo Coelho', 'paulo-coelho'),
    ('Haruki Murakami', 'haruki-murakami'),
    ('Neil Gaiman', 'neil-gaiman'),
    ('Margaret Atwood', 'margaret-atwood'),
    ('Isaac Asimov', 'isaac-asimov'),
    ('Arthur Conan Doyle', 'arthur-conan-doyle'),
    ('Jane Austen', 'jane-austen'),
    ('Charles Dickens', 'charles-dickens'),
    ('Mark Twain', 'mark-twain'),
    ('F. Scott Fitzgerald', 'f-scott-fitzgerald'),
    ('Ernest Hemingway', 'ernest-hemingway'),
    ('Virginia Woolf', 'virginia-woolf'),
    ('Gabriel Garcia Marquez', 'gabriel-garcia-marquez'),
    ('Toni Morrison', 'toni-morrison')
]

adjectives = ['The Great', 'The Hidden', 'A Secret', 'The Dark', 'A Lost', 'The Silent', 'The Last', 'A Beautiful', 'The Broken', 'A Golden', 'The Crimson', 'The Forgotten', 'The Eternal', 'The Wandering', 'The Mystic', 'The Ancient', 'A Noble', 'The Grand', 'The Wild', 'A Distant', 'The Fallen', 'A Gentle', 'The Fierce', 'A Brave', 'The Hollow']
nouns = ['Mystery', 'Journey', 'River', 'Mountain', 'City', 'Star', 'Shadow', 'Light', 'Echo', 'Dream', 'Heart', 'Soul', 'Mind', 'Time', 'World', 'Legend', 'Tale', 'Song', 'Whisper', 'Secret', 'Island', 'Forest', 'Ocean', 'Sky', 'Storm', 'Fire', 'Winter', 'Summer', 'Path', 'Road', 'Kingdom', 'Empire']

# Pre-generate unique titles
all_titles = [f"{adj} {noun}" for adj in adjectives for noun in nouns]
random.shuffle(all_titles)

with open('books_seed.sql', 'w', encoding='utf-8') as f:
    f.write('-- ============================================================\n')
    f.write('-- BOOKS SEED DATA - 400 books (English titles) \n')
    f.write('-- Run this file in pgAdmin or psql \n')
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
    for name, slug in authors:
        auth_values.append(f"('{name}', '{slug}', 'Famous author of many great books.')")
    f.write(',\n'.join(auth_values) + '\nON CONFLICT (slug) DO NOTHING;\n\n')

    # Generate Books
    f.write('-- BOOKS\n')
    f.write('INSERT INTO books (title, slug, isbn, base_price, sale_price, cover_image_url, description, stock_quantity, is_active, publication_date, publisher_id) VALUES\n')
    book_values = []
    for i in range(400):
        title = all_titles[i]
        slug = title.lower().replace(' ', '-')
        isbn = f"978{random.randint(1000000000, 9999999999)}"
        base_price = random.randint(10, 50) * 10000
        sale_price = int(base_price * random.uniform(0.7, 0.9))
        cover = f"https://covers.openlibrary.org/b/id/{random.randint(8000000, 8500000)}-L.jpg"
        desc = f"A wonderful story about {title}. This book explores amazing themes and captivating characters that will keep you hooked until the very end."
        stock = random.randint(10, 500)
        pub_idx = random.randint(1, len(publishers))
        
        pub_slug = publishers[pub_idx-1][1]
        
        val = f"('{title}', '{slug}', '{isbn}', {base_price}, {sale_price}, '{cover}', '{desc}', {stock}, true, '2020-01-01', (SELECT id FROM publishers WHERE slug='{pub_slug}' LIMIT 1))"
        book_values.append(val)
        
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
