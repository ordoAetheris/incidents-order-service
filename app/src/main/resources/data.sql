-- Seed data for order-service
INSERT INTO users (name, email, created_at) VALUES
    ('Alice Johnson', 'alice@example.com', NOW()),
    ('Bob Smith', 'bob@example.com', NOW()),
    ('Charlie Brown', 'charlie@example.com', NOW()),
    ('Diana Prince', 'diana@example.com', NOW()),
    ('Eve Wilson', 'eve@example.com', NOW())
ON CONFLICT (email) DO NOTHING;

INSERT INTO products (name, category, price, stock_quantity) VALUES
    ('Laptop Pro', 'electronics', 1299.99, 50),
    ('Wireless Mouse', 'electronics', 29.99, 200),
    ('Java Book', 'books', 49.99, 100),
    ('Standing Desk', 'furniture', 599.99, 30),
    ('Monitor 27"', 'electronics', 399.99, 75)
ON CONFLICT DO NOTHING;
