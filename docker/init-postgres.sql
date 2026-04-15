-- Sample PostgreSQL schema for Data Dictionary testing

CREATE SCHEMA IF NOT EXISTS sales;
CREATE SCHEMA IF NOT EXISTS inventory;

-- sales schema
CREATE TABLE sales.customers (
    customer_id   SERIAL PRIMARY KEY,
    first_name    VARCHAR(100) NOT NULL,
    last_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(255) UNIQUE NOT NULL,
    phone         VARCHAR(20),
    ssn           VARCHAR(11),
    date_of_birth DATE,
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sales.orders (
    order_id      SERIAL PRIMARY KEY,
    customer_id   INT NOT NULL REFERENCES sales.customers(customer_id),
    order_date    DATE NOT NULL DEFAULT CURRENT_DATE,
    total_amount  NUMERIC(12,2),
    status        VARCHAR(20) DEFAULT 'pending',
    card_number   VARCHAR(19),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sales.order_items (
    item_id       SERIAL PRIMARY KEY,
    order_id      INT NOT NULL REFERENCES sales.orders(order_id),
    product_id    INT NOT NULL,
    quantity      INT NOT NULL DEFAULT 1,
    unit_price    NUMERIC(10,2) NOT NULL
);

-- inventory schema
CREATE TABLE inventory.products (
    product_id    SERIAL PRIMARY KEY,
    sku           VARCHAR(50) UNIQUE NOT NULL,
    name          VARCHAR(255) NOT NULL,
    description   TEXT,
    category      VARCHAR(100),
    unit_price    NUMERIC(10,2),
    stock_qty     INT DEFAULT 0,
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE inventory.warehouses (
    warehouse_id  SERIAL PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    address       VARCHAR(255),
    city          VARCHAR(100),
    zip_code      VARCHAR(10)
);

CREATE TABLE inventory.stock_levels (
    id            SERIAL PRIMARY KEY,
    warehouse_id  INT NOT NULL REFERENCES inventory.warehouses(warehouse_id),
    product_id    INT NOT NULL REFERENCES inventory.products(product_id),
    quantity      INT NOT NULL DEFAULT 0,
    last_updated  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(warehouse_id, product_id)
);

-- seed some data
INSERT INTO inventory.warehouses (name, address, city, zip_code) VALUES
  ('Main Warehouse', '100 Industrial Blvd', 'Seattle', '98101'),
  ('East Coast Hub', '200 Logistics Ave', 'Newark', '07101');

INSERT INTO inventory.products (sku, name, category, unit_price, stock_qty) VALUES
  ('WDG-001', 'Widget A', 'Widgets', 9.99, 500),
  ('WDG-002', 'Widget B', 'Widgets', 14.99, 300),
  ('GDG-001', 'Gadget X', 'Gadgets', 49.99, 120);

INSERT INTO sales.customers (first_name, last_name, email, phone) VALUES
  ('Alice', 'Smith', 'alice@example.com', '555-0101'),
  ('Bob', 'Jones', 'bob@example.com', '555-0102');
