
USE querydb;

-- ==========================================
-- CUSTOMERS
-- ==========================================

ALTER TABLE customers
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT
    COMMENT 'Unique customer identifier. Primary key used to identify customers and join with customer orders.',

    MODIFY COLUMN name VARCHAR(100) DEFAULT NULL
    COMMENT 'Name of the customer, buyer or shopper.',

    MODIFY COLUMN email VARCHAR(150) DEFAULT NULL
    COMMENT 'Customer email address used for contact and communication. Personally identifiable information.',

    MODIFY COLUMN city VARCHAR(100) DEFAULT NULL
    COMMENT 'Residential city of the customer. Represents customer location and geographical region.',

    MODIFY COLUMN created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP
    COMMENT 'Date and time when the customer record was created. Represents customer registration or signup timestamp.';


-- ==========================================
-- ORDERS
-- ==========================================

ALTER TABLE orders
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT
    COMMENT 'Unique order identifier. Primary key for customer purchase orders.',

    MODIFY COLUMN customer_id BIGINT DEFAULT NULL
    COMMENT 'Identifier of the customer who placed the order. References customers.id. A customer may place multiple orders.',

    MODIFY COLUMN order_date DATE DEFAULT NULL
    COMMENT 'Date when the customer placed the order. Represents purchase date and ordering date. Used for recent purchases and date-range filtering.',

    MODIFY COLUMN total_amount DECIMAL(10,2) NOT NULL
    COMMENT 'Total monetary value of an order. Represents order value and purchase amount. Not salary or personal income.';


-- ==========================================
-- PRODUCTS
-- ==========================================

ALTER TABLE products
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT
    COMMENT 'Unique product identifier. Primary key used to identify products and join with order line items.',

    MODIFY COLUMN name VARCHAR(100) DEFAULT NULL
    COMMENT 'Name of the product, merchandise or catalog item.',

    MODIFY COLUMN price DECIMAL(10,2) DEFAULT NULL
    COMMENT 'Catalog unit price of a product. Used for product price comparisons and price-range filtering. Not necessarily the historical purchase price.';


-- ==========================================
-- ORDER ITEMS
-- ==========================================

ALTER TABLE order_items
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT
    COMMENT 'Unique order line item identifier.',

    MODIFY COLUMN order_id BIGINT DEFAULT NULL
    COMMENT 'Identifier of the associated purchase order. References orders.id. An order may contain multiple line items.',

    MODIFY COLUMN product_id BIGINT DEFAULT NULL
    COMMENT 'Identifier of the product included in the order. References products.id.',

    MODIFY COLUMN quantity INT DEFAULT NULL
    COMMENT 'Number of product units included in an order line item. Used for purchased quantity and product sales volume analysis.';
