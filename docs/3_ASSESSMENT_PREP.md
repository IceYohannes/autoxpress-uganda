# Preparing for the Personal Final Assessment

In the assessment you must show that **you** understand this system. Expect to:

1. **demo** it,
2. **answer questions** about the design and the code, and
3. possibly **change something on the spot** (add a field, write a query, fix a rule).

This document prepares you for all three.

---

## A. Study plan (Mon 7 Dec → assessment Fri 11 Dec)

| Day | Goal | Tasks | Done when… |
|---|---|---|---|
| **Mon 7 (evening)** | Get it running | Install XAMPP, JDK 17+ and NetBeans; follow `README.md`; log in as each of the 4 users | You can make a sale and see the stock drop |
| **Tue 8** | Understand the database | Study Guide Parts 1–3; run every query in `03_practice_queries.sql`; draw the ERD **by hand** from memory | You can explain every table and every FK without looking |
| **Wed 9** | Understand the Java | Study Guide Parts 4–8; trace "SAVE SALE" (Part 7) with the code open; read `CustomersPanel` + `CustomerDao` line by line | You can explain the 8 steps of a sale aloud |
| **Thu 10** | Practise like the exam | Do all of **Section D** (modify the code yourself); rehearse the **demo script** twice, timed; answer **Section C** aloud | You can add a column end-to-end without help |
| **Fri 11** | Assessment | Before going in: start XAMPP, reload `01` + `02` SQL for clean data, open the app once to check it works | |

> **Tip:** type a few parts of the code yourself, e.g. rewrite `SuppliersPanel` from an empty file while looking at `CustomersPanel`. Your fingers learn faster than your eyes.

---

## B. Demo script (about 10 minutes)

Reload the demo data first so the numbers match: run `01_schema.sql`, then `02_seed_data.sql`.

1. **Problem (30 s):** "AutoXpress keeps three black books (imports, sales, tire clinic). There's no live stock figure, debts get lost and profit is hard to compute."
2. **Login + roles (1 min):** log in as `clinic / clinic123` and show that it only has the Clinic, Customers and Payments tabs. Log out (File → Log out) and log in as `admin / admin123`.
3. **Dashboard (30 s):** today's sales, money owed, overdue, and items to re-order (Timing belt kit).
4. **4quire book (2 min):** Imports tab → new batch `AX-2026-006`, supplier Pirelli Italy, 2 lines with unit cost and resale price → **SAVE BATCH**. Then Products tab → stock went up.
5. **Sale (2 min):** Sales tab → customer Kampala Boda Fleet → CREDIT → add 2 items → amount paid 200,000 Mobile Money → **SAVE SALE** → receipt.
6. **Database rule (1 min):** try to sell more than the stock → refused. Explain: "The Java checks first, but the **trigger** is the real guard, so even phpMyAdmin can't oversell."
7. **Debt (1 min):** Payments & Debtors → select Kampala Boda Fleet → select the sale → record 100,000 → the balance goes down.
8. **Clinic (1 min):** new job UBA 001Z, puncture repair + wheel balancing → SAVE JOB → set to COMPLETED → it now appears under Payments.
9. **Reports (1 min):** Profit per item sold → Export CSV (opens in Excel); Daily summary (stored procedure).
10. **Close (30 s):** "14 tables in 3NF, FKs and CHECK constraints, 4 triggers, 5 views, 1 procedure, transactions in Java, PreparedStatements against SQL injection, hashed passwords, role-based access."

---

## C. Likely questions, with model answers

### Analysis & design
1. **Why did you split product and batch_item?**
   Cost differs per consignment. The same tire from Italy in November and from Kenya in December can cost different amounts. A product is *what* we sell, and a batch item is *one delivery of it with its own cost and stock*. That gives accurate profit.
2. **Why does sale_item reference batch_item and not product?**
   So we know which batch, and therefore which cost, each sold unit came from. Profit = `unit_price − batch unit_cost`.
3. **How do you handle deferred (credit) payment?**
   `sale.payment_terms = 'CREDIT'` with a required `due_date` (CHECK constraint). Payments are separate rows in `payment`, so a debt can be paid in parts. Balance = total − SUM(payments). The `v_debtors` view lists who owes and what is overdue, and the credit limit is checked before saving.
4. **Explain one many-to-many relationship.**
   Clinic jobs ↔ services. One job can have many services, and one service appears on many jobs. It is resolved by the junction table `clinic_job_service(job_id, service_id, quantity, charge)` with a composite PK.
5. **Show 1NF, 2NF and 3NF on your data.** See the Analysis document §8. Use the 4quire page: repeating items → 1NF; supplier and date depend only on batch_no → 2NF; country depends on supplier → 3NF.
6. **Is your database fully normalised?**
   Yes, to 3NF, with one deliberate exception: `quantity_in_stock` is a stored derived value for speed, kept correct by triggers.
7. **How do you tell individuals from organisations?**
   `customer_type ENUM('INDIVIDUAL','ORGANIZATION')`. Organisations also have a contact person (enforced in the Java form) and usually a TIN.
8. **How do you tell new from used tires?**
   `product.item_condition ENUM('NEW','USED')`.
9. **What are the entities?** Employee, Country, Supplier, Category, Product, Import batch, Batch item, Customer, Sale, Sale item, Payment, Clinic service, Clinic job, Clinic job service.

### SQL / database
10. **Difference between WHERE and HAVING?**
    WHERE filters rows *before* grouping; HAVING filters groups *after* GROUP BY, so it can use SUM or COUNT.
11. **INNER JOIN vs LEFT JOIN?**
    INNER keeps only rows that match in both tables. LEFT keeps every row from the left table, even with no match (NULLs). Example: customers with 0 clinic jobs.
12. **What is a trigger? Show one.**
    SQL that runs automatically on INSERT, UPDATE or DELETE. `trg_sale_item_before_insert` raises `SIGNAL SQLSTATE '45000'` if stock is too low.
13. **What is a view and why use it?**
    A saved SELECT. `v_debtors` hides a UNION of sales and clinic balances, so Java just runs `SELECT * FROM v_debtors`.
14. **What is a stored procedure?** A named SQL program, e.g. `CALL sp_daily_report('2026-12-01')`.
15. **What happens if you delete a customer who has sales?**
    The FK refuses it (error 1451) and the app shows "This record is used elsewhere". That is referential integrity.
16. **What does ON DELETE CASCADE do?** Deleting the parent deletes its children, e.g. deleting a sale deletes its sale_items. That then fires the after-delete trigger, which returns the stock.
17. **What is a transaction? Where do you use one?**
    All-or-nothing. Saving a sale (header + lines + payment), a batch (header + lines) or a clinic job (job + services). `setAutoCommit(false)`, then `commit()`, or `rollback()` on error.
18. **What is ACID?** Atomicity, Consistency, Isolation, Durability (Study Guide §2.9).
19. **Why DECIMAL for money, not FLOAT?** FLOAT is approximate and causes rounding errors. DECIMAL is exact.
20. **What indexes did you add and why?** On `sale(sale_date)`, `clinic_job(date_in)`, `product(product_name)` and `customer(customer_name)`, because we filter and search by them.

### Java
21. **What is JDBC?** Java's standard API for SQL databases. Connector/J is the MySQL driver.
22. **Why PreparedStatement?** It prevents SQL injection (input is sent as data, never as SQL), and it handles quoting and dates correctly.
23. **How are passwords stored?** As a SHA-256 hash of `username:password` (`AuthDao.hash`). Login hashes what was typed and compares hashes. An improvement would be BCrypt with salt.
24. **How does role-based access work?** `Session.user().is("ADMIN","SALES")` in `MainFrame` decides which tabs are added.
25. **What is the DAO pattern?** One class per area that contains all of that area's SQL. The screens never contain SQL, which separates concerns and makes the code easier to change and test.
26. **What is try-with-resources?** `try (Connection con = ...)` closes the connection automatically, even after an error.
27. **How does the JTable get its data?** `Database.query()` turns the ResultSet into a `DefaultTableModel`, and the panel calls `table.setModel(model)`.
28. **What is `this::save` / `e -> refresh()`?** Method reference and lambda: code to run when the button or event happens.
29. **Why `SwingUtilities.invokeLater` in main?** Swing is not thread-safe, so all screen work must happen on the Event Dispatch Thread.
30. **Where is validation done?** In two places. In Java (`Ui.money`, `Ui.positiveInt`, business rules in `saveSale`) for friendly messages, and in the database (constraints, triggers) as the final guarantee.
31. **How is the new sale_id obtained?** `Statement.RETURN_GENERATED_KEYS` + `getGeneratedKeys()`.
32. **What is Maven?** A build tool. `pom.xml` lists the dependency (the MySQL driver), and Maven downloads it and builds the runnable jar.

### "What if…" questions
33. **Two cashiers sell the last tire at the same moment?** Both pass the Java check. But the trigger reads the stock row with `SELECT … FOR UPDATE`, which **locks** it, so the second cashier's transaction waits until the first commits. It then sees stock 0, the trigger refuses, and that whole sale rolls back. As a further safety net, `CHECK (quantity_in_stock >= 0)` makes negative stock impossible.
34. **The supplier's price changes?** That's fine: the new batch has its new unit cost, and old batches keep theirs.
35. **A customer returns a tire?** Currently this means deleting the sale line (the trigger restores stock). A proper improvement would be a `sale_return` table.
36. **How would you back up the data?** phpMyAdmin → Export, or `mysqldump -u root autoxpress_db > backup.sql`.

---

## D. Practise modifying the system (do these yourself)

### D1. Add a new column end-to-end: customer "district"

This is the classic on-the-spot task. There are **four places** to change. Learn the order:

1. **Database:**
   ```sql
   ALTER TABLE customer ADD COLUMN district VARCHAR(50) AFTER address;
   ```
   Also add it to the `CREATE TABLE customer` in `01_schema.sql` for next time.
2. **DAO (`CustomerDao.java`):**
   - `list()`: add `c.district AS District,` to the SELECT;
   - `insert(...)` and `update(...)`: add a `String district` parameter, add `district` to the column list, add one more `?`, and pass `district` in the right position.
3. **Screen (`CustomersPanel.java`):**
   - add the field: `private final JTextField district = new JTextField();`
   - add `"District:", district,` inside `Ui.form(...)`;
   - `loadSelected()`: `district.setText(Ui.text(Ui.cell(table, "District")));`
   - `clearForm()`: add `district` to the array of fields to clear;
   - `add()` and `update()`: pass `Ui.optional(district.getText())` in the same position as the DAO parameter.
4. **Rebuild and test:** Run in NetBeans (or `mvn package`), add a customer with a district, then edit it.

> When it doesn't compile, read the **first** error. It names the file and line. Usually the number or order of parameters doesn't match.

### D2. Add a report
Add one more `REPORTS.put("…", "SELECT … WHERE … BETWEEN ? AND ?")` in `ReportDao.java`. It appears in the Reports drop-down automatically. Try: "Sales per employee":
```sql
SELECT sold_by AS Employee, COUNT(*) AS Sales, SUM(total_amount) AS Value
FROM v_sale_summary WHERE DATE(sale_date) BETWEEN ? AND ? GROUP BY sold_by ORDER BY Value DESC
```

### D3. Add a business rule
"A single sale cannot give more than 20% discount below the resale price."
In `SalesPanel.addToCart()`, after reading `p`:
```java
BigDecimal minimum = c.price().multiply(new BigDecimal("0.80"));
if (p.compareTo(minimum) < 0) {
    throw new IllegalArgumentException("Price is more than 20% below the resale price.");
}
```

### D4. Add a CHECK constraint
"Credit limit cannot exceed 50 million":
```sql
ALTER TABLE customer ADD CONSTRAINT chk_credit_max CHECK (credit_limit <= 50000000);
```
Then try to save a customer with 60,000,000 and read the error.

### D5. Write these queries without looking
- the 3 best-selling products by quantity;
- total imports cost per supplier for November 2026;
- customers who have **never** bought anything (hint: `LEFT JOIN … WHERE s.sale_id IS NULL`);
- the average clinic job value.

---

## E. If something goes wrong during the demo

| Symptom | Fix |
|---|---|
| "Cannot reach the database. Is MySQL (XAMPP) running?" | Start MySQL in the XAMPP Control Panel |
| "Access denied for user 'root'" | Your MySQL root has a password: put it in `db.properties` |
| "Unknown database 'autoxpress_db'" | Run `01_schema.sql` then `02_seed_data.sql` |
| Login says wrong password for admin | You didn't run `02_seed_data.sql`, or ran it before `01`: run both again |
| Numbers differ from this guide | Reload `01` + `02` for fresh demo data |
| Dates show odd times | Check the `serverTimezone=Africa/Kampala` setting in `db.properties` |
