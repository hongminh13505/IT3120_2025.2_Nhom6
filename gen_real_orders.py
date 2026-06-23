import psycopg2
import random
from datetime import datetime, timedelta

def run():
    # Connect to the database
    try:
        conn = psycopg2.connect(
            dbname="fahasa_db",
            user="postgres",
            password="ancutkhong1235",
            host="localhost",
            port="5432"
        )
        cursor = conn.cursor()
    except Exception as e:
        print("Cannot connect to database:", e)
        return

    # Fetch users (get real IDs)
    cursor.execute("SELECT id FROM users")
    users = [row[0] for row in cursor.fetchall()]

    # Fetch books
    cursor.execute("SELECT id, COALESCE(sale_price, base_price) FROM books")
    books = cursor.fetchall()  # list of (id, price)

    # Fetch coupons
    cursor.execute("SELECT id, code, discount_type, value, max_discount_amount, min_order_value FROM coupons WHERE is_active = true")
    coupons = cursor.fetchall()
    # discount_type: PERCENTAGE, FIXED_AMOUNT

    if not users or not books:
        print("No users or books found in DB. Run seed first.")
        return

    STATUS_CHOICES = [
        ('DELIVERED', 150),
        ('PROCESSING', 20),
        ('PENDING', 20),
        ('SHIPPED', 10),
        ('CANCELLED', 10)
    ]
    PAYMENT_METHODS = ['COD', 'VNPAY']

    sql_lines = [
        "TRUNCATE TABLE transactions RESTART IDENTITY CASCADE;",
        "TRUNCATE TABLE order_items RESTART IDENTITY CASCADE;",
        "TRUNCATE TABLE orders RESTART IDENTITY CASCADE;",
        ""
    ]

    orders_sql = ["INSERT INTO orders (user_id, total_amount, status, payment_method, shipping_fee, discount_amount, coupon_id, created_at) VALUES"]
    order_values = []
    item_values = []
    tx_values = []

    statuses = []
    for status, count in STATUS_CHOICES:
        statuses.extend([status] * count)
    random.shuffle(statuses)

    now = datetime.now()

    for i, status in enumerate(statuses):
        user_id = random.choice(users)
        days_ago = random.randint(0, 365)
        created_at = now - timedelta(days=days_ago)
        created_at_str = created_at.strftime("%Y-%m-%d %H:%M:%S")
        
        if status == 'PENDING':
            payment_method = 'COD'
        else:
            payment_method = random.choice(PAYMENT_METHODS)
        
        # Generate items
        num_items = random.randint(1, 4)
        selected_books = random.sample(books, num_items)
        items = []
        subtotal = 0
        for book_id, price in selected_books:
            quantity = random.randint(1, 2)
            # handle decimal prices properly
            price = int(price) if price else 0
            subtotal += price * quantity
            items.append((book_id, quantity, price))
            
        shipping_fee = 0
        discount_amount = 0
        coupon_id = 'NULL'
        
        # 30% chance to apply a coupon
        if random.random() < 0.3 and coupons:
            c_id, c_code, c_type, c_val, c_max, c_min = random.choice(coupons)
            if subtotal >= (c_min or 0):
                coupon_id = c_id
                if c_type == 'PERCENTAGE':
                    discount = (subtotal * c_val) / 100
                    if c_max and discount > c_max:
                        discount = c_max
                    discount_amount = int(discount)
                else:
                    discount_amount = int(c_val)
                    if discount_amount > subtotal:
                        discount_amount = subtotal

        total_amount = subtotal + shipping_fee - discount_amount
        if total_amount < 0:
            total_amount = 0
            
        order_values.append(f"({user_id}, {total_amount}, '{status}', '{payment_method}', {shipping_fee}, {discount_amount}, {coupon_id}, '{created_at_str}')")
        
        order_id = i + 1
        for book_id, quantity, price in items:
            item_values.append(f"({order_id}, {book_id}, {quantity}, {price})")
            
        # Transaction
        if payment_method == 'VNPAY':
            tx_status = 'SUCCESS' if status != 'CANCELLED' else 'FAILED'
            tx_date = created_at_str
        else: # COD
            if status == 'DELIVERED':
                tx_status = 'SUCCESS'
                tx_date = (created_at + timedelta(days=random.randint(1, 3))).strftime("%Y-%m-%d %H:%M:%S")
            elif status == 'CANCELLED':
                tx_status = 'FAILED'
                tx_date = created_at_str
            else:
                tx_status = 'PENDING'
                tx_date = created_at_str
            
        tx_values.append(f"({order_id}, {total_amount}, '{payment_method}', '{tx_status}', '{tx_date}')")

    with open('orders_seed.sql', 'w', encoding='utf-8') as f:
        f.write('\n'.join(sql_lines) + '\n')
        f.write(orders_sql[0] + '\n')
        f.write(',\n'.join(order_values) + ';\n\n')
        
        f.write("INSERT INTO order_items (order_id, book_id, quantity, unit_price) VALUES\n")
        f.write(',\n'.join(item_values) + ';\n\n')
        
        f.write("INSERT INTO transactions (order_id, amount, payment_method, status, transaction_date) VALUES\n")
        f.write(',\n'.join(tx_values) + ';\n')
        
    print("orders_seed.sql generated with real DB data!")

if __name__ == "__main__":
    run()
