-- =====================================================================
--  AutoXpress Uganda Limited  (Kisenyi, Kampala)
--  Tire & Spare Parts Management System  --  DATABASE SCHEMA
--
--  Target: MySQL 8.0+  or  MariaDB 10.4+  (XAMPP / WAMP are fine)
--  Run order:  01_schema.sql  ->  02_seed_data.sql  ->  (03_queries.sql to practise)
--
--  The three black books this replaces:
--    1. The '4quire' import book  -> tables import_batch + batch_item
--    2. The sales book            -> tables sale + sale_item + payment
--    3. The tire clinic book      -> tables clinic_job + clinic_job_service
-- =====================================================================

DROP DATABASE IF EXISTS autoxpress_db;
CREATE DATABASE autoxpress_db CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE autoxpress_db;

-- ---------------------------------------------------------------------
-- 1. EMPLOYEE  -- people who log in and use the system
-- ---------------------------------------------------------------------
CREATE TABLE employee (
    employee_id    INT AUTO_INCREMENT PRIMARY KEY,
    full_name      VARCHAR(100) NOT NULL,
    phone          VARCHAR(20),
    role           ENUM('ADMIN','SALES','STORE','CLINIC') NOT NULL,
    username       VARCHAR(30)  NOT NULL UNIQUE,
    password_hash  CHAR(64)     NOT NULL,          -- SHA-256 of 'username:password' (hex)
    is_active      BOOLEAN      NOT NULL DEFAULT TRUE
);

-- ---------------------------------------------------------------------
-- 2. COUNTRY  -- where goods are imported from (Italy, Germany, Japan...)
-- ---------------------------------------------------------------------
CREATE TABLE country (
    country_code   CHAR(2)     PRIMARY KEY,         -- ISO code e.g. 'JP'
    country_name   VARCHAR(50) NOT NULL UNIQUE
);

-- ---------------------------------------------------------------------
-- 3. SUPPLIER  -- foreign companies that sell to AutoXpress
-- ---------------------------------------------------------------------
CREATE TABLE supplier (
    supplier_id    INT AUTO_INCREMENT PRIMARY KEY,
    supplier_name  VARCHAR(100) NOT NULL,
    country_code   CHAR(2)      NOT NULL,
    phone          VARCHAR(30),
    email          VARCHAR(100),
    address        VARCHAR(200),
    CONSTRAINT fk_supplier_country FOREIGN KEY (country_code) REFERENCES country(country_code)
);

-- ---------------------------------------------------------------------
-- 4. CATEGORY  -- groups products; item_kind says tire or spare part
-- ---------------------------------------------------------------------
CREATE TABLE category (
    category_id    INT AUTO_INCREMENT PRIMARY KEY,
    category_name  VARCHAR(60) NOT NULL UNIQUE,
    item_kind      ENUM('TIRE','SPARE_PART') NOT NULL
);

-- ---------------------------------------------------------------------
-- 5. PRODUCT  -- the catalogue: WHAT we sell (not how many / at what cost)
-- ---------------------------------------------------------------------
CREATE TABLE product (
    product_id     INT AUTO_INCREMENT PRIMARY KEY,
    product_code   VARCHAR(30)  NOT NULL UNIQUE,     -- shop's own code e.g. 'TYR-0001'
    product_name   VARCHAR(100) NOT NULL,
    category_id    INT          NOT NULL,
    brand          VARCHAR(50),
    item_condition ENUM('NEW','USED') NOT NULL DEFAULT 'NEW',
    tire_size      VARCHAR(20),                       -- tires only, e.g. '195/65R15'
    part_number    VARCHAR(40),                       -- spare parts only (manufacturer number)
    vehicle_fit    VARCHAR(100),                      -- e.g. 'Toyota Premio, Allion'
    reorder_level  INT NOT NULL DEFAULT 5,            -- warn when stock falls to this
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category(category_id),
    CONSTRAINT chk_product_reorder CHECK (reorder_level >= 0)
);

-- ---------------------------------------------------------------------
-- 6. IMPORT_BATCH  -- one consignment/shipment (one page of the 4quire book)
-- ---------------------------------------------------------------------
CREATE TABLE import_batch (
    batch_id       INT AUTO_INCREMENT PRIMARY KEY,
    batch_no       VARCHAR(30) NOT NULL UNIQUE,       -- reference on shipping documents
    supplier_id    INT         NOT NULL,
    date_received  DATE        NOT NULL,
    invoice_ref    VARCHAR(50),
    shipping_cost  DECIMAL(14,2) NOT NULL DEFAULT 0,  -- freight + clearing (UGX)
    received_by    INT         NOT NULL,              -- employee who received it
    notes          VARCHAR(255),
    CONSTRAINT fk_batch_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id),
    CONSTRAINT fk_batch_employee FOREIGN KEY (received_by) REFERENCES employee(employee_id),
    CONSTRAINT chk_batch_shipping CHECK (shipping_cost >= 0)
);

-- ---------------------------------------------------------------------
-- 7. BATCH_ITEM  -- each line of a batch: product, quantity, unit cost, resale price
--    Stock is tracked PER BATCH, so we always know the real cost of what we sell.
-- ---------------------------------------------------------------------
CREATE TABLE batch_item (
    batch_item_id     INT AUTO_INCREMENT PRIMARY KEY,
    batch_id          INT NOT NULL,
    product_id        INT NOT NULL,
    quantity_received INT NOT NULL,
    quantity_in_stock INT NOT NULL,                    -- kept up to date by triggers below
    unit_cost         DECIMAL(14,2) NOT NULL,          -- what we paid per unit (UGX)
    resale_price      DECIMAL(14,2) NOT NULL,          -- planned selling price per unit
    CONSTRAINT fk_bi_batch   FOREIGN KEY (batch_id)   REFERENCES import_batch(batch_id) ON DELETE CASCADE,
    CONSTRAINT fk_bi_product FOREIGN KEY (product_id) REFERENCES product(product_id),
    CONSTRAINT uq_bi_batch_product UNIQUE (batch_id, product_id),
    CONSTRAINT chk_bi_qty   CHECK (quantity_received > 0 AND quantity_in_stock >= 0
                                   AND quantity_in_stock <= quantity_received),
    CONSTRAINT chk_bi_money CHECK (unit_cost >= 0 AND resale_price >= 0)
);

-- ---------------------------------------------------------------------
-- 8. CUSTOMER  -- individuals and organisations
-- ---------------------------------------------------------------------
CREATE TABLE customer (
    customer_id     INT AUTO_INCREMENT PRIMARY KEY,
    customer_type   ENUM('INDIVIDUAL','ORGANIZATION') NOT NULL,
    customer_name   VARCHAR(100) NOT NULL,              -- person's name or company name
    contact_person  VARCHAR(100),                       -- organisations only
    phone           VARCHAR(20),
    email           VARCHAR(100),
    address         VARCHAR(200),
    tin             VARCHAR(20),                        -- URA Tax Identification Number
    credit_limit    DECIMAL(14,2) NOT NULL DEFAULT 0,   -- max unpaid balance allowed
    date_registered DATE NOT NULL DEFAULT (CURRENT_DATE),
    CONSTRAINT chk_customer_credit CHECK (credit_limit >= 0)
);

-- ---------------------------------------------------------------------
-- 9. SALE  -- header of one sale (one entry in the sales book)
-- ---------------------------------------------------------------------
CREATE TABLE sale (
    sale_id        INT AUTO_INCREMENT PRIMARY KEY,      -- also the receipt number
    customer_id    INT      NOT NULL,
    employee_id    INT      NOT NULL,                   -- who made the sale
    sale_date      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payment_terms  ENUM('CASH','CREDIT') NOT NULL,      -- CREDIT = deferred payment
    due_date       DATE,                                -- required when CREDIT
    notes          VARCHAR(255),
    CONSTRAINT fk_sale_customer FOREIGN KEY (customer_id) REFERENCES customer(customer_id),
    CONSTRAINT fk_sale_employee FOREIGN KEY (employee_id) REFERENCES employee(employee_id),
    CONSTRAINT chk_sale_due CHECK (payment_terms = 'CASH' OR due_date IS NOT NULL)
);

-- ---------------------------------------------------------------------
-- 10. SALE_ITEM  -- the lines of a sale. Points at batch_item (not product)
--     so we know which batch the tire came from and its exact cost.
-- ---------------------------------------------------------------------
CREATE TABLE sale_item (
    sale_item_id   INT AUTO_INCREMENT PRIMARY KEY,
    sale_id        INT NOT NULL,
    batch_item_id  INT NOT NULL,
    quantity       INT NOT NULL,
    unit_price     DECIMAL(14,2) NOT NULL,              -- actual price charged (may be negotiated)
    CONSTRAINT fk_si_sale  FOREIGN KEY (sale_id)       REFERENCES sale(sale_id) ON DELETE CASCADE,
    CONSTRAINT fk_si_batch FOREIGN KEY (batch_item_id) REFERENCES batch_item(batch_item_id),
    CONSTRAINT uq_si UNIQUE (sale_id, batch_item_id),
    CONSTRAINT chk_si CHECK (quantity > 0 AND unit_price >= 0)
);

-- ---------------------------------------------------------------------
-- 11. CLINIC_SERVICE  -- price list of the tire clinic
-- ---------------------------------------------------------------------
CREATE TABLE clinic_service (
    service_id      INT AUTO_INCREMENT PRIMARY KEY,
    service_name    VARCHAR(60) NOT NULL UNIQUE,
    standard_charge DECIMAL(14,2) NOT NULL,
    CONSTRAINT chk_service_charge CHECK (standard_charge >= 0)
);

-- ---------------------------------------------------------------------
-- 12. CLINIC_JOB  -- a vehicle/tire brought in for repair (tire clinic book)
-- ---------------------------------------------------------------------
CREATE TABLE clinic_job (
    job_id          INT AUTO_INCREMENT PRIMARY KEY,
    customer_id     INT NOT NULL,
    vehicle_reg     VARCHAR(15) NOT NULL,               -- e.g. 'UBA 123X'
    vehicle_make    VARCHAR(50),
    tire_details    VARCHAR(100),                       -- size / position / brand of damaged tire
    problem         VARCHAR(255),
    date_in         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_out        DATETIME,
    status          ENUM('RECEIVED','IN_PROGRESS','COMPLETED','COLLECTED','CANCELLED')
                    NOT NULL DEFAULT 'RECEIVED',
    technician_id   INT,
    payment_terms   ENUM('CASH','CREDIT') NOT NULL DEFAULT 'CASH',
    CONSTRAINT fk_job_customer   FOREIGN KEY (customer_id)   REFERENCES customer(customer_id),
    CONSTRAINT fk_job_technician FOREIGN KEY (technician_id) REFERENCES employee(employee_id),
    CONSTRAINT chk_job_dates CHECK (date_out IS NULL OR date_out >= date_in)
);

-- ---------------------------------------------------------------------
-- 13. CLINIC_JOB_SERVICE  -- which services were done on a job (many-to-many)
-- ---------------------------------------------------------------------
CREATE TABLE clinic_job_service (
    job_id      INT NOT NULL,
    service_id  INT NOT NULL,
    quantity    INT NOT NULL DEFAULT 1,                 -- e.g. 2 punctures repaired
    charge      DECIMAL(14,2) NOT NULL,                 -- charge per unit actually applied
    PRIMARY KEY (job_id, service_id),                   -- composite primary key
    CONSTRAINT fk_js_job     FOREIGN KEY (job_id)     REFERENCES clinic_job(job_id) ON DELETE CASCADE,
    CONSTRAINT fk_js_service FOREIGN KEY (service_id) REFERENCES clinic_service(service_id),
    CONSTRAINT chk_js CHECK (quantity > 0 AND charge >= 0)
);

-- ---------------------------------------------------------------------
-- 14. PAYMENT  -- money received, for a sale OR a clinic job.
--     Cash sales get one payment immediately; credit sales get several later.
-- ---------------------------------------------------------------------
CREATE TABLE payment (
    payment_id     INT AUTO_INCREMENT PRIMARY KEY,
    sale_id        INT,
    job_id         INT,
    amount         DECIMAL(14,2) NOT NULL,
    payment_date   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    method         ENUM('CASH','MOBILE_MONEY','BANK','CHEQUE') NOT NULL,
    reference      VARCHAR(50),                         -- mobile money / cheque / bank ref
    received_by    INT NOT NULL,
    -- No ON DELETE CASCADE here: MySQL 8 does not allow it on columns used in a CHECK constraint,
    -- and a sale/job that has been paid should not be deletable anyway.
    CONSTRAINT fk_pay_sale     FOREIGN KEY (sale_id)     REFERENCES sale(sale_id),
    CONSTRAINT fk_pay_job      FOREIGN KEY (job_id)      REFERENCES clinic_job(job_id),
    CONSTRAINT fk_pay_employee FOREIGN KEY (received_by) REFERENCES employee(employee_id),
    CONSTRAINT chk_pay_amount  CHECK (amount > 0),
    -- exactly ONE of sale_id / job_id must be filled in
    CONSTRAINT chk_pay_target  CHECK ((sale_id IS NOT NULL AND job_id IS NULL)
                                   OR (sale_id IS NULL AND job_id IS NOT NULL))
);

-- Indexes on columns we search/filter by a lot (foreign keys already get one)
CREATE INDEX idx_sale_date    ON sale(sale_date);
CREATE INDEX idx_job_date     ON clinic_job(date_in);
CREATE INDEX idx_product_name ON product(product_name);
CREATE INDEX idx_customer_nm  ON customer(customer_name);

-- =====================================================================
--  TRIGGERS  -- rules the DATABASE enforces automatically
-- =====================================================================
DELIMITER //

-- New batch line: everything received is in stock.
CREATE TRIGGER trg_batch_item_before_insert
BEFORE INSERT ON batch_item
FOR EACH ROW
BEGIN
    SET NEW.quantity_in_stock = NEW.quantity_received;
END//

-- Before selling: refuse if there is not enough stock in that batch.
CREATE TRIGGER trg_sale_item_before_insert
BEFORE INSERT ON sale_item
FOR EACH ROW
BEGIN
    DECLARE available INT;
    -- FOR UPDATE locks this stock row until our transaction ends, so two cashiers
    -- selling the last tire at the same moment are handled one after the other.
    SELECT quantity_in_stock INTO available
      FROM batch_item WHERE batch_item_id = NEW.batch_item_id FOR UPDATE;
    IF available IS NULL OR available < NEW.quantity THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Not enough stock in this batch for the quantity requested';
    END IF;
END//

-- After selling: reduce stock.
CREATE TRIGGER trg_sale_item_after_insert
AFTER INSERT ON sale_item
FOR EACH ROW
BEGIN
    UPDATE batch_item
       SET quantity_in_stock = quantity_in_stock - NEW.quantity
     WHERE batch_item_id = NEW.batch_item_id;
END//

-- If a sale line is deleted (sale cancelled): put the stock back.
CREATE TRIGGER trg_sale_item_after_delete
AFTER DELETE ON sale_item
FOR EACH ROW
BEGIN
    UPDATE batch_item
       SET quantity_in_stock = quantity_in_stock + OLD.quantity
     WHERE batch_item_id = OLD.batch_item_id;
END//

DELIMITER ;

-- =====================================================================
--  VIEWS  -- saved queries the Java program reads like tables
-- =====================================================================

-- Current stock per product (all batches added together)
CREATE VIEW v_stock AS
SELECT p.product_id, p.product_code, p.product_name, c.category_name, c.item_kind,
       p.brand, p.item_condition, p.tire_size, p.part_number, p.vehicle_fit,
       COALESCE(SUM(bi.quantity_in_stock), 0) AS in_stock,
       p.reorder_level,
       CASE WHEN COALESCE(SUM(bi.quantity_in_stock), 0) <= p.reorder_level
            THEN 'REORDER' ELSE 'OK' END AS stock_status
  FROM product p
  JOIN category c        ON c.category_id = p.category_id
  LEFT JOIN batch_item bi ON bi.product_id = p.product_id
 GROUP BY p.product_id, p.product_code, p.product_name, c.category_name, c.item_kind,
          p.brand, p.item_condition, p.tire_size, p.part_number, p.vehicle_fit, p.reorder_level;

-- Every sale with its total, amount paid and balance still owed
CREATE VIEW v_sale_summary AS
SELECT s.sale_id, s.sale_date, s.customer_id, cu.customer_name, s.payment_terms, s.due_date,
       e.full_name AS sold_by,
       (SELECT COALESCE(SUM(si.quantity * si.unit_price), 0)
          FROM sale_item si WHERE si.sale_id = s.sale_id)              AS total_amount,
       (SELECT COALESCE(SUM(pa.amount), 0)
          FROM payment pa WHERE pa.sale_id = s.sale_id)                 AS amount_paid
  FROM sale s
  JOIN customer cu ON cu.customer_id = s.customer_id
  JOIN employee e  ON e.employee_id  = s.employee_id;

-- Every clinic job with its total charge and amount paid
CREATE VIEW v_job_summary AS
SELECT j.job_id, j.date_in, j.date_out, j.status, j.customer_id, cu.customer_name,
       j.vehicle_reg, j.vehicle_make, j.tire_details, j.payment_terms,
       e.full_name AS technician,
       (SELECT COALESCE(SUM(js.quantity * js.charge), 0)
          FROM clinic_job_service js WHERE js.job_id = j.job_id)        AS total_amount,
       (SELECT COALESCE(SUM(pa.amount), 0)
          FROM payment pa WHERE pa.job_id = j.job_id)                    AS amount_paid
  FROM clinic_job j
  JOIN customer cu     ON cu.customer_id = j.customer_id
  LEFT JOIN employee e ON e.employee_id  = j.technician_id;

-- Debtors: customers who still owe money (sales + clinic), with overdue amounts
CREATE VIEW v_debtors AS
SELECT cu.customer_id, cu.customer_name, cu.customer_type, cu.phone, cu.credit_limit,
       SUM(d.balance)                                         AS balance_owed,
       SUM(CASE WHEN d.due_date < CURRENT_DATE THEN d.balance ELSE 0 END) AS overdue
  FROM customer cu
  JOIN (SELECT customer_id, total_amount - amount_paid AS balance, due_date
          FROM v_sale_summary
        UNION ALL
        SELECT customer_id, total_amount - amount_paid, DATE(date_in)
          FROM v_job_summary WHERE status IN ('COMPLETED','COLLECTED')) d
    ON d.customer_id = cu.customer_id
 GROUP BY cu.customer_id, cu.customer_name, cu.customer_type, cu.phone, cu.credit_limit
HAVING SUM(d.balance) > 0;

-- Profit on every sale line = (price charged - what that batch cost us) x quantity
CREATE VIEW v_sale_profit AS
SELECT si.sale_item_id, s.sale_id, s.sale_date, p.product_code, p.product_name,
       ib.batch_no, si.quantity, si.unit_price, bi.unit_cost,
       si.quantity * si.unit_price                    AS revenue,
       si.quantity * bi.unit_cost                     AS cost,
       si.quantity * (si.unit_price - bi.unit_cost)   AS profit
  FROM sale_item si
  JOIN sale s          ON s.sale_id        = si.sale_id
  JOIN batch_item bi   ON bi.batch_item_id = si.batch_item_id
  JOIN import_batch ib ON ib.batch_id      = bi.batch_id
  JOIN product p       ON p.product_id     = bi.product_id;

-- =====================================================================
--  STORED PROCEDURE  -- a one-line daily report: CALL sp_daily_report('2026-12-01');
-- =====================================================================
DELIMITER //
CREATE PROCEDURE sp_daily_report(IN p_day DATE)
BEGIN
    SELECT p_day                                                            AS report_date,
           (SELECT COUNT(*) FROM sale WHERE DATE(sale_date) = p_day)        AS number_of_sales,
           (SELECT COALESCE(SUM(revenue), 0) FROM v_sale_profit
             WHERE DATE(sale_date) = p_day)                                 AS sales_revenue,
           (SELECT COALESCE(SUM(profit), 0) FROM v_sale_profit
             WHERE DATE(sale_date) = p_day)                                 AS sales_profit,
           (SELECT COUNT(*) FROM clinic_job WHERE DATE(date_in) = p_day)    AS clinic_jobs,
           (SELECT COALESCE(SUM(total_amount), 0) FROM v_job_summary
             WHERE DATE(date_in) = p_day AND status <> 'CANCELLED')         AS clinic_revenue,
           (SELECT COALESCE(SUM(amount), 0) FROM payment
             WHERE DATE(payment_date) = p_day)                              AS cash_collected;
END//
DELIMITER ;
