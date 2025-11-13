-- Drop existing tables if they exist
BEGIN
EXECUTE IMMEDIATE 'DROP TABLE MCS.orders CASCADE CONSTRAINTS';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -942 THEN
            RAISE;
END IF;
END;
/

BEGIN
EXECUTE IMMEDIATE 'DROP TABLE MCS.products CASCADE CONSTRAINTS';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -942 THEN
            RAISE;
END IF;
END;
/

BEGIN
EXECUTE IMMEDIATE 'DROP TABLE MCS.customers CASCADE CONSTRAINTS';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -942 THEN
            RAISE;
END IF;
END;
/

-- Create Customers table
CREATE TABLE MCS.customers (
                               customer_id NUMBER(10) PRIMARY KEY,
                               customer_code VARCHAR2(20) NOT NULL UNIQUE,
                               first_name VARCHAR2(50) NOT NULL,
                               last_name VARCHAR2(50) NOT NULL,
                               email VARCHAR2(100) UNIQUE,
                               phone VARCHAR2(20),
                               address VARCHAR2(200),
                               city VARCHAR2(50),
                               state VARCHAR2(50),
                               zip_code VARCHAR2(10),
                               created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                               updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                               status VARCHAR2(10) DEFAULT 'ACTIVE'
);

-- Create Products table
CREATE TABLE MCS.products (
                              product_id NUMBER(10) PRIMARY KEY,
                              product_sku VARCHAR2(30) NOT NULL UNIQUE,
                              product_name VARCHAR2(100) NOT NULL,
                              description VARCHAR2(500),
                              category VARCHAR2(50) NOT NULL,
                              unit_price NUMBER(10,2) NOT NULL,
                              stock_quantity NUMBER(8) DEFAULT 0,
                              reorder_level NUMBER(8) DEFAULT 0,
                              supplier_id NUMBER(10),
                              created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                              updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                              is_active CHAR(1) DEFAULT 'Y'
);

-- Create Orders table
CREATE TABLE MCS.orders (
                            order_id NUMBER(15) PRIMARY KEY,
                            order_number VARCHAR2(25) NOT NULL UNIQUE,
                            customer_id NUMBER(10) NOT NULL,
                            order_date TIMESTAMP NOT NULL,
                            required_date TIMESTAMP,
                            shipped_date TIMESTAMP,
                            order_status VARCHAR2(20) DEFAULT 'PENDING',
                            total_amount NUMBER(12,2) NOT NULL,
                            tax_amount NUMBER(10,2) DEFAULT 0,
                            shipping_amount NUMBER(10,2) DEFAULT 0,
                            payment_method VARCHAR2(30),
                            shipping_address VARCHAR2(200),
                            notes VARCHAR2(500),
                            created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                            updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                            CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id)
                                REFERENCES MCS.customers(customer_id)
);

-- Create Order Items table
CREATE TABLE MCS.order_items (
                                 order_item_id NUMBER(15) PRIMARY KEY,
                                 order_id NUMBER(15) NOT NULL,
                                 product_id NUMBER(10) NOT NULL,
                                 quantity NUMBER(8) NOT NULL,
                                 unit_price NUMBER(10,2) NOT NULL,
                                 discount NUMBER(5,2) DEFAULT 0,
                                 line_total NUMBER(12,2) GENERATED ALWAYS AS (quantity * unit_price * (1 - discount)) VIRTUAL,
                                 created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                 CONSTRAINT fk_order_items_order FOREIGN KEY (order_id)
                                     REFERENCES MCS.orders(order_id) ON DELETE CASCADE,
                                 CONSTRAINT fk_order_items_product FOREIGN KEY (product_id)
                                     REFERENCES MCS.products(product_id)
);

-- Create indexes for better performance
CREATE INDEX idx_customers_email ON MCS.customers(email);
CREATE INDEX idx_customers_city ON MCS.customers(city);
CREATE INDEX idx_products_category ON MCS.products(category);
CREATE INDEX idx_orders_customer_id ON MCS.orders(customer_id);
CREATE INDEX idx_orders_order_date ON MCS.orders(order_date);
CREATE INDEX idx_orders_status ON MCS.orders(order_status);
CREATE INDEX idx_order_items_order_id ON MCS.order_items(order_id);
CREATE INDEX idx_order_items_product_id ON MCS.order_items(product_id);

-- Create sequences for primary keys
CREATE SEQUENCE MCS.customer_seq START WITH 1 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE MCS.product_seq START WITH 1 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE MCS.order_seq START WITH 1 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE MCS.order_item_seq START WITH 1 INCREMENT BY 1 NOCACHE NOCYCLE;

-- Create comments for documentation
COMMENT ON TABLE MCS.customers IS 'Stores customer master data';
COMMENT ON TABLE MCS.products IS 'Stores product catalog information';
COMMENT ON TABLE MCS.orders IS 'Stores order header information';
COMMENT ON TABLE MCS.order_items IS 'Stores order line items';

COMMIT;