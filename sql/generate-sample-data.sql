
USE querydb;

DROP PROCEDURE IF EXISTS generate_sample_data;

DELIMITER $$

CREATE PROCEDURE generate_sample_data(
    IN customer_count INT,
    IN product_count INT,
    IN order_count INT,
    IN items_per_order INT
)
BEGIN

    DECLARE i INT DEFAULT 0;
    DECLARE j INT DEFAULT 0;

    DECLARE customer_base BIGINT;
    DECLARE product_base BIGINT;
    DECLARE order_base BIGINT;

    DECLARE selected_customer BIGINT;
    DECLARE selected_product BIGINT;
    DECLARE current_order BIGINT;

    DECLARE product_price DECIMAL(10,2);
    DECLARE item_quantity INT;
    DECLARE order_total DECIMAL(10,2);

    DECLARE EXIT HANDLER FOR SQLEXCEPTION
BEGIN
ROLLBACK;
RESIGNAL;
END;

    IF customer_count IS NULL OR customer_count <= 0
        OR product_count IS NULL OR product_count <= 0
        OR order_count IS NULL OR order_count <= 0
        OR items_per_order IS NULL OR items_per_order <= 0
    THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Counts must be positive';
END IF;

START TRANSACTION;

SELECT COALESCE(MAX(id), 0)
INTO customer_base
FROM customers;

SELECT COALESCE(MAX(id), 0)
INTO product_base
FROM products;

SELECT COALESCE(MAX(id), 0)
INTO order_base
FROM orders;

-- =====================================
-- 1. GENERATE CUSTOMERS
-- =====================================

SET i = 1;

    WHILE i <= customer_count DO

        INSERT INTO customers (
            id, name, email, city, created_at
        )
        VALUES (
            customer_base + i,

            CONCAT(
                ELT(
                    FLOOR(1 + RAND() * 10),
                    'Rahul', 'Amit', 'Priya', 'Sneha',
                    'Arjun', 'Neha', 'Rohit', 'Divya',
                    'Karan', 'Anjali'
                ),
                ' ',
                ELT(
                    FLOOR(1 + RAND() * 10),
                    'Sharma', 'Singh', 'Kumar', 'Gupta',
                    'Patel', 'Rao', 'Verma', 'Das',
                    'Shah', 'Reddy'
                )
            ),

            CONCAT(
                'demo_customer_',
                customer_base + i,
                '@example.com'
            ),

            ELT(
                FLOOR(1 + RAND() * 10),
                'Bangalore', 'Mumbai', 'Delhi',
                'Hyderabad', 'Pune', 'Chennai',
                'Kolkata', 'Ahmedabad', 'Jaipur',
                'Lucknow'
            ),

            DATE_SUB(
                NOW(),
                INTERVAL (730 + FLOOR(RAND() * 365)) DAY
            )
        );

        SET i = i + 1;

END WHILE;

    -- =====================================
    -- 2. GENERATE PRODUCTS
    -- =====================================

    SET i = 1;

    WHILE i <= product_count DO

        INSERT INTO products (
            id, name, price
        )
        VALUES (
            product_base + i,

            CONCAT(
                ELT(
                    FLOOR(1 + RAND() * 15),
                    'Laptop', 'Smartphone', 'Keyboard',
                    'Mouse', 'Monitor', 'Headphones',
                    'Power Bank', 'Smartwatch',
                    'Tablet', 'SSD', 'Webcam',
                    'Speaker', 'Printer', 'Router',
                    'USB Hub'
                ),
                ' - Model ',
                product_base + i
            ),

            ROUND(100 + RAND() * 99900, 2)
        );

        SET i = i + 1;

END WHILE;

    -- =====================================
    -- 3. GENERATE ORDERS AND ORDER ITEMS
    -- =====================================

    SET i = 1;

    WHILE i <= order_count DO

        -- Reserve approximately 10% of customers
        -- without orders for anti-join testing.

        SET selected_customer =
            customer_base + 1 +
            FLOOR(
                RAND() *
                GREATEST(1, FLOOR(customer_count * 0.9))
            );

        SET current_order = order_base + i;

INSERT INTO orders (
    id,
    customer_id,
    order_date,
    total_amount
)
VALUES (
           current_order,
           selected_customer,
           DATE_SUB(
                   CURDATE(),
                   INTERVAL FLOOR(RAND() * 730) DAY
            ),
           0
       );

SET j = 1;
        SET order_total = 0;

        WHILE j <= items_per_order DO

            -- Reserve approximately 10% of products
            -- that have never been purchased.

            SET selected_product =
                product_base + 1 +
                FLOOR(
                    RAND() *
                    GREATEST(1, FLOOR(product_count * 0.9))
                );

            SET item_quantity =
                FLOOR(1 + RAND() * 5);

SELECT price
INTO product_price
FROM products
WHERE id = selected_product;

INSERT INTO order_items (
    order_id,
    product_id,
    quantity
)
VALUES (
           current_order,
           selected_product,
           item_quantity
       );

SET order_total =
                order_total +
                (product_price * item_quantity);

            SET j = j + 1;

END WHILE;

UPDATE orders
SET total_amount = order_total
WHERE id = current_order;

SET i = i + 1;

END WHILE;

COMMIT;

SELECT
    customer_count AS customers_generated,
    product_count AS products_generated,
    order_count AS orders_generated,
    order_count * items_per_order
                   AS order_items_generated,
    'SUCCESS' AS status;

END$$

DELIMITER ;

-- Customers, Products, Orders, Items per order

CALL generate_sample_data(1000, 500, 10000, 3);
