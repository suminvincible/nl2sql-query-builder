USE querydb;

DROP PROCEDURE IF EXISTS generate_tables;

DELIMITER $$

CREATE PROCEDURE generate_tables()

BEGIN

    DECLARE i INT DEFAULT 1;
    DECLARE domain_id INT;
    DECLARE domain_name VARCHAR(50);
    DECLARE table_name_value VARCHAR(100);
    DECLARE column_definition TEXT;
    DECLARE table_description VARCHAR(255);

    WHILE i <= 996 DO

        SET domain_id = MOD(i, 12);

CASE domain_id

            WHEN 0 THEN

                SET domain_name = 'finance';

                SET column_definition =
                    'account_number VARCHAR(50),
                     transaction_amount DECIMAL(15,2),
                     transaction_type VARCHAR(30)';

                SET table_description =
                    'Financial account transaction records';

WHEN 1 THEN

                SET domain_name = 'employee';

                SET column_definition =
                    'employee_name VARCHAR(100),
                     department VARCHAR(100),
                     salary DECIMAL(12,2),
                     joining_date DATE';

                SET table_description =
                    'Employee payroll and department records';

WHEN 2 THEN

                SET domain_name = 'inventory';

                SET column_definition =
                    'sku VARCHAR(50),
                     warehouse_code VARCHAR(50),
                     available_quantity INT,
                     reserved_quantity INT';

                SET table_description =
                    'Warehouse inventory and stock availability';

WHEN 3 THEN

                SET domain_name = 'shipment';

                SET column_definition =
                    'tracking_number VARCHAR(100),
                     carrier VARCHAR(100),
                     shipment_status VARCHAR(30),
                     delivery_date DATE';

                SET table_description =
                    'Logistics shipment tracking records';

WHEN 4 THEN

                SET domain_name = 'insurance';

                SET column_definition =
                    'policy_number VARCHAR(50),
                     premium_amount DECIMAL(12,2),
                     coverage_amount DECIMAL(15,2),
                     expiry_date DATE';

                SET table_description =
                    'Insurance policy and premium information';

WHEN 5 THEN

                SET domain_name = 'marketing';

                SET column_definition =
                    'campaign_name VARCHAR(100),
                     campaign_budget DECIMAL(12,2),
                     impressions BIGINT,
                     conversions INT';

                SET table_description =
                    'Marketing campaign performance metrics';

WHEN 6 THEN

                SET domain_name = 'support';

                SET column_definition =
                    'ticket_number VARCHAR(50),
                     issue_category VARCHAR(100),
                     priority VARCHAR(20),
                     resolution_time INT';

                SET table_description =
                    'Customer support ticket information';

WHEN 7 THEN

                SET domain_name = 'supplier';

                SET column_definition =
                    'supplier_name VARCHAR(100),
                     contract_number VARCHAR(50),
                     supply_cost DECIMAL(12,2),
                     contract_expiry DATE';

                SET table_description =
                    'Supplier contracts and procurement records';

WHEN 8 THEN

                SET domain_name = 'audit';

                SET column_definition =
                    'actor_id BIGINT,
                     action_type VARCHAR(50),
                     resource_name VARCHAR(100),
                     event_timestamp TIMESTAMP';

                SET table_description =
                    'Application audit and activity logs';

WHEN 9 THEN

                SET domain_name = 'subscription';

                SET column_definition =
                    'subscription_number VARCHAR(50),
                     plan_name VARCHAR(100),
                     recurring_fee DECIMAL(12,2),
                     renewal_date DATE';

                SET table_description =
                    'Subscription plans and recurring billing';

WHEN 10 THEN

                SET domain_name = 'manufacturing';

                SET column_definition =
                    'batch_number VARCHAR(50),
                     machine_code VARCHAR(50),
                     production_quantity INT,
                     defect_quantity INT';

                SET table_description =
                    'Manufacturing production and quality metrics';

ELSE

                SET domain_name = 'analytics';

                SET column_definition =
                    'metric_name VARCHAR(100),
                     metric_value DECIMAL(15,4),
                     reporting_date DATE,
                     reporting_region VARCHAR(100)';

                SET table_description =
                    'Business analytics and reporting metrics';

END CASE;

        SET table_name_value = CONCAT(
            'scale_',
            domain_name,
            '_',
            LPAD(i, 4, '0')
        );

        SET @ddl = CONCAT(

            'CREATE TABLE IF NOT EXISTS `',

            table_name_value,

            '` (
                id BIGINT PRIMARY KEY AUTO_INCREMENT,
                ',

            column_definition,

            ',
                created_at TIMESTAMP
                    DEFAULT CURRENT_TIMESTAMP
            ) ENGINE=InnoDB COMMENT=',

            QUOTE(table_description)

        );

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

SET i = i + 1;

END WHILE;

END$$

DELIMITER ;

CALL generate_tables();

DROP PROCEDURE IF EXISTS generate_tables;

SELECT COUNT(*) AS total_tables
FROM information_schema.tables
WHERE table_schema = 'querydb'
  AND table_type = 'BASE TABLE';