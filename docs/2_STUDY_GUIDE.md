# Study Guide: Understand Every Part of the AutoXpress System

This guide assumes you know **nothing** yet. Read it in order. Each part says **which file to open next to it**.
Don't try to memorise code. Aim to be able to **explain why each piece exists**, because that is what an assessor tests.

**Reading order (about 8–10 hours in total):**

| Part | Topic | Time | Open alongside |
|---|---|---|---|
| 1 | The big picture | 20 min | `docs/screenshots/` |
| 2 | Databases from zero | 2 h | `database/01_schema.sql` |
| 3 | SQL you must be able to write | 1.5 h | `database/03_practice_queries.sql` |
| 4 | Java from zero (only what this project uses) | 1.5 h | `App.java`, `model/` |
| 5 | JDBC: how Java talks to MySQL | 1 h | `db/Database.java`, `dao/SaleDao.java` |
| 6 | Swing: how the screens are built | 1 h | `ui/CustomersPanel.java` |
| 7 | Trace one full action: "SAVE SALE" | 1 h | `ui/SalesPanel.java` → `dao/SaleDao.java` → triggers |
| 8 | File-by-file map | 30 min | the whole `src/` folder |
| 9 | Glossary | reference | |

---

## Part 1: The big picture

The shop has three paper books. We replace them with:

1. **A MySQL database** (`autoxpress_db`), which stores everything in **tables** and enforces rules ("you cannot sell more than you have").
2. **A Java desktop program**, with windows, buttons and tables that staff use. It reads from and writes to the database.

```
  Staff  ──clicks──►  Java program (Swing windows)  ──SQL──►  MySQL database
                         ▲                                         │
                         └────────────── rows of data ◄────────────┘
```

| Paper book | Becomes these tables | And this screen (tab) |
|---|---|---|
| '4quire' import book | `import_batch`, `batch_item` | **Imports (4quire book)** |
| Sales book | `sale`, `sale_item`, `payment` | **Sales**, **Payments & Debtors** |
| Tire clinic book | `clinic_job`, `clinic_job_service` | **Tire Clinic** |

Supporting tables: `supplier`, `country`, `product`, `category`, `customer`, `employee` and `clinic_service`.

**Life of a tire in the system:**
1. A container arrives from Japan. The storekeeper records a **batch** with 60 used Bridgestone tires at UGX 75,000 each and a resale price of UGX 130,000. Stock becomes 60.
2. Kampala Boda Fleet buys 10 on **credit**. A **sale** is saved, stock drops to 50 automatically, and the customer now **owes** money.
3. Next week they pay part of it. A **payment** is recorded and the debt goes down.
4. The manager opens **Reports → Profit per item sold** and sees (125,000 − 75,000) × 10 = 500,000 profit.

---

## Part 2: Databases from zero

### 2.1 Table, row, column

A **table** is like one ruled page of a book with column headings.

`customer` table:

| customer_id | customer_type | customer_name | phone | credit_limit |
|---|---|---|---|---|
| 2 | INDIVIDUAL | John Mugisha | 0772 555 101 | 0 |
| 4 | ORGANIZATION | Kampala Boda Fleet Ltd | 0414 555 103 | 10,000,000 |

- **Column** (field or attribute): one kind of information, such as `phone`.
- **Row** (record or tuple): one customer.
- **Data type**: what a column may hold, such as `INT` (whole number), `VARCHAR(100)` (text up to 100 characters), `DECIMAL(14,2)` (exact money amount), `DATE`, `DATETIME`, or `ENUM('CASH','CREDIT')` (one value from a fixed list).

### 2.2 Keys: the most important idea

- **Primary key (PK):** a column whose value is **unique** for every row and **never empty**. It is how we point at exactly one row. Here we use `AUTO_INCREMENT` ids, so MySQL numbers rows 1, 2, 3… by itself.
- **Foreign key (FK):** a column that holds **another table's primary key**. It is how tables are linked.

```sql
CREATE TABLE sale (
    sale_id     INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    ...
    CONSTRAINT fk_sale_customer FOREIGN KEY (customer_id) REFERENCES customer(customer_id)
);
```

This means "every sale belongs to a customer that **exists**". MySQL will:
- refuse a sale for customer 999 if there is no such customer, and
- refuse to delete a customer who has sales (error 1451). We show that as *"This record is used elsewhere"*.

That protection is called **referential integrity**.

- **Unique key (UK):** must be unique but is not the main id, e.g. `product_code`, `username`, `batch_no`.
- **Composite key:** a key made of two columns together, e.g. `clinic_job_service` uses `PRIMARY KEY (job_id, service_id)`.

### 2.3 Relationships (cardinality)

| Type | Meaning | Example here | How it is built |
|---|---|---|---|
| One-to-many (1:M) | one A has many B | one customer → many sales | FK in the "many" table (`sale.customer_id`) |
| Many-to-many (M:N) | many A ↔ many B | jobs ↔ services | a **junction table** `clinic_job_service` with two FKs |
| One-to-one (1:1) | rare | (not used) | FK + UNIQUE |

Open the ERD in `docs/1_SYSTEM_ANALYSIS_AND_DESIGN.md` §7 and find each relationship.

### 2.4 Constraints: rules the database enforces

| Constraint | Example in our schema | What it stops |
|---|---|---|
| `NOT NULL` | `customer_name VARCHAR(100) NOT NULL` | a customer without a name |
| `UNIQUE` | `username ... UNIQUE` | two users with the same login |
| `CHECK` | `CHECK (quantity > 0 AND unit_price >= 0)` | selling −3 tires |
| `CHECK` (two columns) | `CHECK (payment_terms = 'CASH' OR due_date IS NOT NULL)` | credit sale with no due date |
| `DEFAULT` | `status ... DEFAULT 'RECEIVED'` | (fills a value if none is given) |
| `FOREIGN KEY` | `REFERENCES customer(customer_id)` | links to things that don't exist |

**Why put rules in the database and not only in Java?** The database is the last line of defence. Even if someone uses phpMyAdmin directly, or the Java code has a bug, the data stays correct.

### 2.5 The five families of SQL commands

| Family | Stands for | Commands | Used in |
|---|---|---|---|
| DDL | Data **Definition** | `CREATE`, `ALTER`, `DROP` | `01_schema.sql` |
| DML | Data **Manipulation** | `INSERT`, `UPDATE`, `DELETE` | `02_seed_data.sql`, DAOs |
| DQL | Data **Query** | `SELECT` | reports, every list |
| DCL | Data **Control** | `GRANT`, `REVOKE` | (setting up a MySQL user) |
| TCL | **Transaction** Control | `COMMIT`, `ROLLBACK` | `SaleDao.save()` |

### 2.6 Views

A **view** is a saved `SELECT` that you can query like a table. Example (`v_stock`): instead of writing a long join and `SUM` every time, Java just runs `SELECT * FROM v_stock`.
**Why:** it keeps complicated logic in one place, it's reused by many screens and reports, and the queries become simpler.

### 2.7 Triggers

A **trigger** is code the database runs **automatically** when a row is inserted, updated or deleted.

```sql
CREATE TRIGGER trg_sale_item_before_insert
BEFORE INSERT ON sale_item          -- runs just before a sale line is saved
FOR EACH ROW
BEGIN
    DECLARE available INT;
    SELECT quantity_in_stock INTO available
      FROM batch_item WHERE batch_item_id = NEW.batch_item_id;   -- NEW = the row being inserted
    IF available IS NULL OR available < NEW.quantity THEN
        SIGNAL SQLSTATE '45000'                                   -- raise an error = cancel the insert
            SET MESSAGE_TEXT = 'Not enough stock in this batch for the quantity requested';
    END IF;
END
```

Then `trg_sale_item_after_insert` subtracts the quantity from stock.
`NEW` means the new row and `OLD` means the row being deleted.
`DELIMITER //` is needed only in the script, so the `;` inside the trigger doesn't end the `CREATE TRIGGER` too early.

### 2.8 Stored procedures

A **stored procedure** is a named program kept in the database, run with `CALL`:
`CALL sp_daily_report('2026-12-01');` returns one row with the day's sales, profit, clinic jobs and cash collected.

### 2.9 Transactions and ACID

A **transaction** is a group of SQL statements that must succeed **together or not at all**.
A sale is 1 `sale` row + several `sale_item` rows + 1 `payment` row. If the third item fails (out of stock), we must **not** keep the first two. So:

```java
con.setAutoCommit(false);   // BEGIN
... insert sale, items, payment ...
con.commit();               // all good: save everything
// on any error:
con.rollback();             // undo everything
```

**ACID** is what a transaction guarantees:
- **Atomicity**: all or nothing.
- **Consistency**: rules (constraints) always hold.
- **Isolation**: two cashiers selling at once don't mix up each other's work.
- **Durability**: once committed, the data survives a power cut.

### 2.10 Indexes

An index works like the index at the back of a textbook: it lets MySQL find rows without reading the whole table. We added `idx_sale_date` because reports filter sales by date. PKs, UNIQUE columns and FKs get indexes automatically.

### 2.11 Normalisation (short version)

Normalisation means organising tables so that **each fact is stored once**. The full worked example from the 4quire book to 3NF is in `1_SYSTEM_ANALYSIS_AND_DESIGN.md` §8. Remember this one sentence:
> Every non-key column must depend on **the key (1NF), the whole key (2NF), and nothing but the key (3NF)**.

---

## Part 3: SQL you must be able to write

Open `database/03_practice_queries.sql` in phpMyAdmin (SQL tab) or MySQL Workbench and run each query. For each, say aloud what it returns.

**The patterns, from simplest to hardest:**

```sql
-- 1. filter
SELECT * FROM product WHERE item_condition = 'USED';

-- 2. join two tables (match FK to PK)
SELECT s.supplier_name, c.country_name
FROM supplier s JOIN country c ON c.country_code = s.country_code;

-- 3. LEFT JOIN keeps rows with no match (customers with 0 jobs still appear)
SELECT cu.customer_name, COUNT(j.job_id)
FROM customer cu LEFT JOIN clinic_job j ON j.customer_id = cu.customer_id
GROUP BY cu.customer_id, cu.customer_name;

-- 4. aggregate per group: SUM / COUNT / AVG / MIN / MAX + GROUP BY
SELECT payment_terms, COUNT(*) AS sales, SUM(total_amount) AS value
FROM v_sale_summary GROUP BY payment_terms;

-- 5. HAVING filters groups (WHERE filters rows BEFORE grouping)
... GROUP BY customer_id HAVING SUM(total_amount) > 2000000;

-- 6. sub-query
SELECT product_name FROM product
WHERE product_id NOT IN (SELECT bi.product_id FROM sale_item si
                         JOIN batch_item bi ON bi.batch_item_id = si.batch_item_id);

-- 7. insert / update / delete
INSERT INTO customer (customer_type, customer_name, phone) VALUES ('INDIVIDUAL', 'Amina N.', '0700 000000');
UPDATE product SET reorder_level = 10 WHERE product_code = 'TYR-0001';
DELETE FROM customer WHERE customer_id = 7;
```

**Exercise (do these yourself, answers at the bottom of this guide):**
1. List all suppliers from Japan.
2. Total quantity of tires (not parts) still in stock.
3. The customer who has bought the most (by value).
4. Clinic jobs that are not yet collected.
5. Raise the standard charge of "Wheel balancing" to 20,000.

---

## Part 4: Java from zero (only what this project uses)

### 4.1 Class, object, method

- A **class** is a blueprint, e.g. `class CustomersPanel`.
- An **object** is one thing built from it: `new CustomersPanel()`.
- A **method** is an action: `refresh()`, `add()`, `delete()`.
- A **field** is data an object holds: `private final JTextField name = new JTextField();`

### 4.2 Package and import

`package ug.autoxpress.dao;` puts the class in a folder-like group.
`import ug.autoxpress.db.Database;` lets this file use the `Database` class from another package.

Our packages are the **layers** of the application:

| Package | Layer | Contains |
|---|---|---|
| `ug.autoxpress` | start | `App` (main method) |
| `ug.autoxpress.ui` | presentation | windows and tabs (Swing) |
| `ug.autoxpress.dao` | data access | all SQL |
| `ug.autoxpress.db` | connection | `Database` (JDBC) |
| `ug.autoxpress.model` | data holders | `Item`, `Line`, `Employee`, `Session`, `Choice` |

### 4.3 `static`

`static` means "belongs to the class, not to an object". We call `Database.getConnection()` without writing `new Database()`.
All the DAO methods are static, e.g. `CustomerDao.list("")`.

### 4.4 `record`

```java
public record Item(int id, String label) { ... }
```

This is a short way to write a class that just holds values. Java generates the constructor, `id()`, `label()`, `equals` and `toString` for you.
`Item` is used in drop-downs: the user **sees** the label and the program **uses** the id.

### 4.5 Exceptions: `try` / `catch`

When something goes wrong, Java **throws an exception**. We **catch** it and show a message instead of crashing:

```java
try {
    CustomerDao.delete(selectedId);
} catch (Exception e) {
    Ui.error(this, e);   // friendly message box
}
```

- `SQLException` means the database refused something.
- `IllegalArgumentException` is the one *we* throw when the user typed something wrong, e.g. `Ui.positiveInt("Quantity", "abc")`.

### 4.6 try-with-resources

```java
try (Connection con = Database.getConnection();
     PreparedStatement ps = con.prepareStatement(sql)) {
    ...
}   // con and ps are closed automatically here, even if an error happened
```

Forgetting to close connections eventually makes MySQL refuse new ones. This syntax makes that impossible.

### 4.7 Lambdas and method references (the `->` and `::`)

```java
Ui.button("Add new", this::add);                 // when clicked, run this object's add() method
search.addActionListener(e -> refresh());        // when Enter is pressed, run refresh()
```

These are short ways of saying "here is the code to run **later**, when the event happens".

### 4.8 Collections

`List<Line> cart = new ArrayList<>();` is a growable list. Its methods include `cart.add(...)`, `cart.remove(i)`, `cart.isEmpty()` and `cart.stream()...sum()`.

### 4.9 Why `BigDecimal` for money?

`double` cannot store some decimals exactly (`0.1 + 0.2 = 0.30000000000000004`). For money we use `BigDecimal` in Java and `DECIMAL(14,2)` in MySQL, which are exact.

---

## Part 5: JDBC (how Java talks to MySQL)

**JDBC** (Java DataBase Connectivity) is Java's standard way to run SQL. The **MySQL Connector/J** driver (downloaded by Maven, see `pom.xml`) does the actual talking.

The five objects to know:

| Object | What it is | Where |
|---|---|---|
| `DriverManager` | opens connections from a URL | `Database.getConnection()` |
| `Connection` | one open line to the database | everywhere, inside try-with-resources |
| `PreparedStatement` | an SQL command with `?` placeholders | all DAOs |
| `ResultSet` | the rows a SELECT returned; move with `rs.next()` | `Database.query()` |
| `ResultSetMetaData` | column names and types of a ResultSet | `Database.toTableModel()` |

The connection URL is in `src/main/resources/db.properties`:
```
db.url=jdbc:mysql://localhost:3306/autoxpress_db?...
db.user=root
db.password=
```
`localhost` = this computer; `3306` = MySQL's port; `autoxpress_db` = our database.

### 5.1 Why `?` placeholders (PreparedStatement), never `+` string joining

**Bad** (SQL injection):
```java
"SELECT * FROM employee WHERE username = '" + typed + "'"
```
If someone types `' OR '1'='1` as the username, the query matches every user, and they get in without a password.

**Good** (what we do):
```java
PreparedStatement ps = con.prepareStatement("SELECT ... WHERE username = ? AND password_hash = ?");
ps.setObject(1, username);     // the driver sends it as DATA, never as SQL
```
`Database.bind(ps, a, b, c)` simply fills `?` number 1, 2 and 3 in order.

### 5.2 Getting the id MySQL just created

```java
con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
ps.executeUpdate();
ResultSet keys = ps.getGeneratedKeys();  keys.next();  int saleId = keys.getInt(1);
```
We need the new `sale_id` so we can insert the `sale_item` rows that point at it.

### 5.3 Turning rows into a screen table

`Database.query(sql, params)` runs a SELECT and converts the `ResultSet` into a `DefaultTableModel`. A `JTable` can show that directly with `table.setModel(...)`. The column headings come from the SQL aliases, e.g. `customer_name AS Name`.

---

## Part 6: Swing (how the screens are built)

**Swing** is Java's built-in toolkit for desktop windows.

| Swing class | What it is | Example |
|---|---|---|
| `JFrame` | a main window | `MainFrame` |
| `JDialog` | a pop-up window | `LoginDialog` |
| `JPanel` | a container that groups components | every tab is a `JPanel` |
| `JTabbedPane` | tabs | the main tabs |
| `JTextField` / `JPasswordField` | text boxes | name, password |
| `JComboBox` | drop-down list | customer, supplier |
| `JButton` | button | Save, Delete |
| `JTable` | grid of rows | every list |
| `JOptionPane` | ready-made message and confirm boxes | `Ui.info`, `Ui.confirm` |

**Layouts** decide where things go:
- `BorderLayout`: NORTH / SOUTH / EAST / WEST / CENTER.
- `FlowLayout`: things in a row, like words in a sentence (button rows).
- `GridBagLayout`: a flexible grid. `Ui.form()` uses it to put labels on the left and fields on the right.
- `GridLayout`: an equal grid (the dashboard cards).
- `JSplitPane`: two areas with a draggable divider.

**Events:** a button does nothing until you add a **listener**:
```java
JButton b = new JButton("Save");
b.addActionListener(e -> save());   // Ui.button(...) does exactly this
```
The table selection listener (`table.getSelectionModel().addListSelectionListener(...)`) is what copies a clicked row into the form.

**The CRUD screen pattern** is used in Customers, Suppliers, Products and Admin. Learn it once in `CustomersPanel.java`:

1. `refresh()` loads the table from the DAO.
2. Click a row → `loadSelected()` copies its values into the form and remembers `selectedId`.
3. **Add new** → `add()` validates → `CustomerDao.insert(...)` → refresh.
4. **Update** → `update()` needs a `selectedId` → `CustomerDao.update(...)`.
5. **Delete** → confirm → `CustomerDao.delete(...)`. The FK stops the delete if the customer has sales.
6. **Clear / New** → empties the form and sets `selectedId = null`.

**Refreshable:** each tab implements `refresh()`. `MainFrame` calls it whenever you open the tab, so the lists are always current. For example, a batch received in Imports appears in the Sales stock drop-down next time you open Sales.

---

## Part 7: Trace one full action, "SAVE SALE"

This is the single most valuable thing to understand. Follow it in the code.

**Scenario:** Sarah sells 4 Pirelli P1 tires to Kampala Boda Fleet on credit, and they pay 300,000 now by Mobile Money.

1. **Opening the tab**: `MainFrame` sees the Sales tab selected and calls `SalesPanel.refresh()`:
   - `CustomerDao.items()` fills the Customer drop-down.
   - `SaleDao.stockChoices()` fills "Item in stock" with **every batch line that still has stock** (`WHERE quantity_in_stock > 0`).
2. **Choosing the item**: the `stock` combo's listener puts the batch's **resale price** (from the 4quire data) into the price box. Sarah may change it, because prices can be negotiated.
3. **Add to cart** → `addToCart()`:
   - `Ui.positiveInt` and `Ui.money` check the typed numbers.
   - It checks that the quantity is not more than `available` (a friendly early check).
   - It adds a `Line(batchItemId, label, qty, price, null)` to the `cart` list and redraws the cart table and total.
4. **Terms = CREDIT**: the due-date box is enabled and defaults to 30 days ahead.
5. **SAVE SALE** → `saveSale()` checks the **business rules**:
   - cart not empty, and paid ≤ total;
   - a CASH sale must be fully paid;
   - a walk-in customer cannot take credit;
   - the due date is valid and not in the past;
   - the **credit limit**: current debt + this sale − paid now ≤ limit, otherwise it asks for confirmation.
6. **`SaleDao.save(...)`** opens one connection and starts a **transaction**:
   - `INSERT INTO sale ...` → gets the new `sale_id` (generated keys);
   - for each line, `INSERT INTO sale_item ...`
     - → **trigger `trg_sale_item_before_insert`** checks stock again (the *real* guard, in case two cashiers sell the last tire at the same moment);
     - → **trigger `trg_sale_item_after_insert`** subtracts from `batch_item.quantity_in_stock`;
   - `INSERT INTO payment ...` for the 300,000;
   - `commit()`. If anything failed, `rollback()` and nothing is saved.
7. **Back in the panel**: the cart is cleared, the panel refreshes (the stock now shows 4 fewer) and `receiptDialog(saleId)` shows the receipt from `SaleDao.receipt()`, with a **Print** button.
8. **Afterwards**: `v_sale_summary` now shows total 1,160,000 and paid 300,000, so `v_debtors` adds 860,000 to what the customer owes. The **Payments & Debtors** tab and the **Dashboard** show it immediately, because they read those views.

If you can explain these 8 steps, you can explain the whole system: every other screen is a simpler version of this.

---

## Part 8: File-by-file map

### Database (`database/`)
| File | What it does |
|---|---|
| `01_schema.sql` | Creates the database, 14 tables, constraints, 4 triggers, 5 views, 1 procedure, indexes |
| `02_seed_data.sql` | Demo data: 4 users, 5 suppliers, 10 products, 5 batches, 6 customers, sales, clinic jobs |
| `03_practice_queries.sql` | 12 report queries + trigger demos to practise with |

### Java (`src/main/java/ug/autoxpress/`)
| File | Lines | Role |
|---|---|---|
| `App.java` | 27 | `main()`: sets the look and shows the login |
| `db/Database.java` | 166 | connection + helpers `query`, `update`, `scalar`, `items`, `strings`, `bind` |
| `model/Item.java` | 12 | id + label for drop-downs |
| `model/Choice.java` | 15 | drop-down choice that also carries stock and price |
| `model/Line.java` | 20 | one line of a cart, batch or clinic job |
| `model/Employee.java` | 14 | the logged-in user + `is(roles…)` |
| `model/Session.java` | 15 | remembers who is logged in |
| `dao/AuthDao.java` | 75 | SHA-256 hashing, login, user accounts |
| `dao/SupplierDao.java` | 51 | supplier CRUD, countries |
| `dao/ProductDao.java` | 62 | product CRUD, search, categories |
| `dao/BatchDao.java` | 89 | 4quire book: list, lines, **save batch (transaction)**, delete |
| `dao/CustomerDao.java` | 60 | customer CRUD, balance, credit limit |
| `dao/SaleDao.java` | 154 | stock choices, **save sale (transaction)**, history, receipt |
| `dao/PaymentDao.java` | 50 | debtors, unpaid items, record payment |
| `dao/ClinicDao.java` | 118 | jobs, services, **save job (transaction)**, status |
| `dao/ReportDao.java` | 115 | all report SQL, procedure call, dashboard figures |
| `ui/Ui.java` | 253 | shared helpers: messages, validation, forms, tables, CSV export |
| `ui/Refreshable.java` | 6 | interface: "this tab can reload itself" |
| `ui/LoginDialog.java` | 62 | login window |
| `ui/MainFrame.java` | 90 | main window, **role-based tabs**, menu |
| `ui/DashboardPanel.java` | 83 | figure cards + low-stock list |
| `ui/SalesPanel.java` | 305 | new sale + cart + receipt + sales book |
| `ui/CustomersPanel.java` | 162 | CRUD pattern (learn this one first) |
| `ui/SuppliersPanel.java` | 156 | CRUD + add country |
| `ui/ProductsPanel.java` | 208 | CRUD + search + tire/part rule + export |
| `ui/BatchesPanel.java` | 213 | receive batch with lines |
| `ui/PaymentsPanel.java` | 119 | debtors → unpaid → record payment |
| `ui/ClinicPanel.java` | 260 | job card + services + status |
| `ui/ReportsPanel.java` | 75 | pick report + dates → run / print / CSV |
| `ui/AdminPanel.java` | 172 | users + clinic price list |

---

## Part 9: Glossary

| Term | Plain meaning |
|---|---|
| **RDBMS** | Relational DataBase Management System: MySQL, MariaDB, Oracle, SQL Server |
| **Schema** | The design/structure of the database (tables, columns, rules) |
| **Entity** | A "thing" we store data about (customer, sale) → becomes a table |
| **Attribute** | A property of an entity → becomes a column |
| **Cardinality** | How many of one entity relate to another (1:M, M:N) |
| **Referential integrity** | FKs always point at rows that exist |
| **CRUD** | Create, Read, Update, Delete |
| **DAO** | Data Access Object: a class whose only job is talking to the database |
| **JDBC** | Java's standard API for SQL databases |
| **Driver** | The library that implements JDBC for one database (Connector/J for MySQL) |
| **SQL injection** | An attack where typed text becomes part of the SQL; stopped by PreparedStatement |
| **Hash** | One-way scrambling (SHA-256). You can check a password against it but never read it back |
| **Transaction** | All-or-nothing group of SQL statements |
| **Trigger** | SQL that runs automatically on INSERT, UPDATE or DELETE |
| **View** | A saved SELECT used like a table |
| **Stored procedure** | A named SQL program, run with CALL |
| **EDT** | Event Dispatch Thread: the one thread Swing screens must run on (`SwingUtilities.invokeLater`) |
| **Maven** | Build tool: downloads libraries and builds the jar (`pom.xml`) |
| **FIFO** | First In, First Out: we list the oldest batch first so old stock sells first |

---

## Answers to the Part 3 exercises

```sql
-- 1
SELECT supplier_name FROM supplier WHERE country_code = 'JP';
-- 2
SELECT SUM(in_stock) FROM v_stock WHERE item_kind = 'TIRE';
-- 3
SELECT customer_name, SUM(total_amount) AS bought FROM v_sale_summary
GROUP BY customer_id, customer_name ORDER BY bought DESC LIMIT 1;
-- 4
SELECT * FROM clinic_job WHERE status IN ('RECEIVED','IN_PROGRESS','COMPLETED');
-- 5
UPDATE clinic_service SET standard_charge = 20000 WHERE service_name = 'Wheel balancing';
```
