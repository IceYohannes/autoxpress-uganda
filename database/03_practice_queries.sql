-- =====================================================================
--  AutoXpress Uganda -- PRACTICE / REPORT QUERIES
--  Run them one at a time and make sure you can EXPLAIN each one.
--  (Assessors often ask you to write or explain queries like these.)
-- =====================================================================
USE autoxpress_db;

-- Q1. Simple SELECT with WHERE: all NEW tires
SELECT product_code, product_name, brand, tire_size
  FROM product p JOIN category c ON c.category_id = p.category_id
 WHERE c.item_kind = 'TIRE' AND p.item_condition = 'NEW';

-- Q2. INNER JOIN: suppliers and the country they are in
SELECT s.supplier_name, co.country_name
  FROM supplier s
  JOIN country co ON co.country_code = s.country_code
 ORDER BY co.country_name;

-- Q3. Read the 4quire book: every batch line with supplier, cost and margin
SELECT ib.batch_no, ib.date_received, s.supplier_name, p.product_name,
       bi.quantity_received, bi.quantity_in_stock, bi.unit_cost, bi.resale_price,
       bi.resale_price - bi.unit_cost AS margin_per_unit
  FROM batch_item bi
  JOIN import_batch ib ON ib.batch_id   = bi.batch_id
  JOIN supplier s      ON s.supplier_id = ib.supplier_id
  JOIN product p       ON p.product_id  = bi.product_id
 ORDER BY ib.date_received, ib.batch_no;

-- Q4. GROUP BY + aggregate: value of goods imported from each country
SELECT co.country_name,
       COUNT(DISTINCT ib.batch_id)                  AS batches,
       SUM(bi.quantity_received * bi.unit_cost)     AS goods_cost_ugx
  FROM import_batch ib
  JOIN supplier s   ON s.supplier_id   = ib.supplier_id
  JOIN country co   ON co.country_code = s.country_code
  JOIN batch_item bi ON bi.batch_id    = ib.batch_id
 GROUP BY co.country_name
 ORDER BY goods_cost_ugx DESC;

-- Q5. Using a VIEW: products that need re-ordering
SELECT product_code, product_name, in_stock, reorder_level
  FROM v_stock WHERE stock_status = 'REORDER';

-- Q6. Debtors (customers on deferred payment who still owe)
SELECT * FROM v_debtors ORDER BY balance_owed DESC;

-- Q7. HAVING: customers who have bought more than UGX 2,000,000 in total
SELECT customer_name, SUM(total_amount) AS total_bought
  FROM v_sale_summary
 GROUP BY customer_id, customer_name
HAVING SUM(total_amount) > 2000000;

-- Q8. Sub-query: products that have NEVER been sold
SELECT product_code, product_name
  FROM product
 WHERE product_id NOT IN (SELECT bi.product_id
                            FROM sale_item si
                            JOIN batch_item bi ON bi.batch_item_id = si.batch_item_id);

-- Q9. LEFT JOIN: every customer and how many clinic jobs they brought (0 included)
SELECT cu.customer_name, COUNT(j.job_id) AS clinic_jobs
  FROM customer cu
  LEFT JOIN clinic_job j ON j.customer_id = cu.customer_id
 GROUP BY cu.customer_id, cu.customer_name;

-- Q10. Profit per month
SELECT DATE_FORMAT(sale_date, '%Y-%m') AS month,
       SUM(revenue) AS revenue, SUM(cost) AS cost, SUM(profit) AS profit
  FROM v_sale_profit
 GROUP BY DATE_FORMAT(sale_date, '%Y-%m');

-- Q11. Most popular clinic services
SELECT cs.service_name, SUM(js.quantity) AS times_done, SUM(js.quantity * js.charge) AS income
  FROM clinic_job_service js
  JOIN clinic_service cs ON cs.service_id = js.service_id
 GROUP BY cs.service_name
 ORDER BY times_done DESC;

-- Q12. Stored procedure: daily summary
CALL sp_daily_report('2026-12-01');

-- ---------------------------------------------------------------------
-- DEMONSTRATE THE TRIGGERS (try these, then look at the error / stock)
-- ---------------------------------------------------------------------
-- Stock of batch line 8 (Gates timing kit) is 4. Selling 10 must FAIL:
--   INSERT INTO sale (customer_id, employee_id, payment_terms) VALUES (1, 2, 'CASH');
--   INSERT INTO sale_item (sale_id, batch_item_id, quantity, unit_price)
--        VALUES (LAST_INSERT_ID(), 8, 10, 450000);
--   -> ERROR 1644 (45000): Not enough stock in this batch for the quantity requested
--
-- CHECK constraint demo: a credit sale without a due date must FAIL:
--   INSERT INTO sale (customer_id, employee_id, payment_terms) VALUES (4, 2, 'CREDIT');
