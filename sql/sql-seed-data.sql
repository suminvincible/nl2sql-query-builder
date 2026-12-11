CREATE TABLE customers (

                           id BIGINT PRIMARY KEY AUTO_INCREMENT,

                           name VARCHAR(100),

                           email VARCHAR(150),

                           city VARCHAR(100),

                           created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP

);


CREATE TABLE products (

                          id BIGINT PRIMARY KEY AUTO_INCREMENT,

                          name VARCHAR(100),

                          price DECIMAL(10,2)

);


CREATE TABLE orders (

                        id BIGINT PRIMARY KEY AUTO_INCREMENT,

                        customer_id BIGINT,

                        order_date DATE,

                        total_amount DECIMAL(10,2),

                        CONSTRAINT fk_customer
                            FOREIGN KEY(customer_id)
                                REFERENCES customers(id)

);


CREATE TABLE order_items (

                             id BIGINT PRIMARY KEY AUTO_INCREMENT,

                             order_id BIGINT,

                             product_id BIGINT,

                             quantity INT,

                             CONSTRAINT fk_order
                                 FOREIGN KEY(order_id)
                                     REFERENCES orders(id),

                             CONSTRAINT fk_product
                                 FOREIGN KEY(product_id)
                                     REFERENCES products(id)

);