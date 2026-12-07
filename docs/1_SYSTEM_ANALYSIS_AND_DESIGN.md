# AutoXpress Uganda Limited: System Analysis & Design

*Tire and Spare Parts Management System. Analysis, modelling and design report.*

---

## 1. Background

AutoXpress Uganda Limited is in **Kisenyi, Kampala**. It:

- imports **brand-new and used tires** for all kinds of vehicles,
- imports **spare parts** from **Italy, Germany, Japan, Kenya and China**,
- sells to **individuals and organisations**, for **cash** or on **deferred payment (credit)**,
- runs a **tire clinic** that repairs and services damaged tires.

Today all records are kept by hand in **three black books**:

| Book | What is written in it |
|---|---|
| **'4quire' import book** | Each imported batch/unit: supplier, date, items, quantity, **unit cost**, **resale price**, etc. |
| **Sales book** | Each sale: customer, items, quantity, price, cash or credit |
| **Tire clinic book** | Each vehicle or tire brought in for repair, the work done and the charge |

## 2. Problems with the current (manual) system

1. **No real-time stock figure.** To know how many 195/65R15 tires are left, someone has to add up the import book and subtract the sales book.
2. **Profit is hard to work out.** The cost is in one book and the selling price is in another.
3. **Debts get lost.** Credit sales are written in the sales book, but nothing lists who still owes money or whose debt is overdue.
4. **Errors and fraud.** Wrong totals and torn or missing pages go unnoticed, and nobody knows who wrote which entry.
5. **Slow reports.** Monthly sales, profit and imports-per-country reports take days by hand.
6. **No backup.** If a book is lost or damaged, its records are gone for good.

## 3. Objectives of the new system

- **Main objective:** digitalise the three books into one relational database with a Java desktop interface.
- **Specific objectives:**
  1. Record imported batches with their unit cost and resale price, so stock increases automatically.
  2. Record cash and credit sales, so stock decreases automatically and overselling is impossible.
  3. Track debtors, partial payments and overdue amounts.
  4. Record tire clinic jobs, the services done and the charges.
  5. Produce reports: stock, re-order list, sales, profit, imports by country, debtors and clinic jobs.
  6. Control access with logins and roles.

## 4. Requirements

### 4.1 Functional requirements (what the system must DO)

| # | Requirement | Where in the system |
|---|---|---|
| FR1 | Log in with a username and password; show only the screens allowed for the user's role | `LoginDialog`, `MainFrame` |
| FR2 | Add, edit and delete suppliers and their countries | Suppliers tab |
| FR3 | Add, edit, delete and search products (tires and spare parts, new or used) | Products & Stock tab |
| FR4 | Record an import batch with many lines (qty, unit cost, resale price) | Imports (4quire book) tab |
| FR5 | Register customers (individual or organisation, credit limit) | Customers tab |
| FR6 | Record a sale with many items; cash or credit; print a receipt | Sales tab |
| FR7 | Refuse a sale if there is not enough stock | DB trigger + Sales tab |
| FR8 | Record payments (full or partial) against credit sales and clinic jobs | Payments & Debtors tab |
| FR9 | Record tire clinic jobs, the services done and the job status | Tire Clinic tab |
| FR10 | Reports, printable and exportable to Excel (CSV) | Reports tab |
| FR11 | Manage user accounts and the clinic price list | Admin tab |

### 4.2 Non-functional requirements (how WELL it must do it)

- **Security:** passwords are stored only as SHA-256 hashes; all SQL uses `PreparedStatement`, which blocks SQL injection; access is controlled by role.
- **Integrity:** primary keys, foreign keys, `CHECK` constraints, triggers and transactions keep the data correct.
- **Usability:** simple tabbed screens and plain-English error messages.
- **Performance:** indexes on the columns that are searched most.
- **Portability:** Java runs on Windows, Linux and macOS, and MySQL/MariaDB comes free with XAMPP.
- **Backup:** the whole database can be backed up with `mysqldump` or phpMyAdmin → Export.

### 4.3 Users (actors) and roles

| Role | Typical person | Can use |
|---|---|---|
| ADMIN | Manager / owner | Everything |
| SALES | Sales attendant | Dashboard, Sales, Customers, Payments, Products, Reports |
| STORE | Storekeeper | Dashboard, Products, Imports, Suppliers, Reports |
| CLINIC | Tire clinic technician | Dashboard, Tire Clinic, Customers, Payments, Reports |

## 5. Context diagram (Level-0 Data Flow Diagram)

```mermaid
flowchart LR
    SUP[Supplier] -- goods + invoice --> SYS((AutoXpress<br/>Management<br/>System))
    SYS -- order / batch records --> SUP
    CUS[Customer] -- order, payment, damaged tire --> SYS
    SYS -- receipt, repaired tire, balance --> CUS
    STAFF[Staff: Sales / Store / Clinic] -- sales, batches, jobs --> SYS
    SYS -- stock levels, job list --> STAFF
    MGR[Manager] -- users, prices --> SYS
    SYS -- reports: profit, debtors, stock --> MGR
```

## 6. Level-1 Data Flow Diagram (main processes)

```mermaid
flowchart TB
    SUP[Supplier] --> P1[1.0 Receive import batch]
    P1 --> D1[(D1 Batches & stock)]
    CUS[Customer] --> P2[2.0 Make sale]
    D1 --> P2
    P2 --> D2[(D2 Sales)]
    P2 -- reduce stock --> D1
    CUS --> P3[3.0 Receive payment]
    D2 --> P3
    P3 --> D3[(D3 Payments)]
    CUS --> P4[4.0 Tire clinic job]
    P4 --> D4[(D4 Clinic jobs)]
    D1 & D2 & D3 & D4 --> P5[5.0 Produce reports]
    P5 --> MGR[Manager]
```

## 7. Entity-Relationship Diagram (ERD)

```mermaid
erDiagram
    COUNTRY ||--o{ SUPPLIER : "is home of"
    SUPPLIER ||--o{ IMPORT_BATCH : "supplies"
    EMPLOYEE ||--o{ IMPORT_BATCH : "receives"
    IMPORT_BATCH ||--|{ BATCH_ITEM : "contains"
    CATEGORY ||--o{ PRODUCT : "groups"
    PRODUCT ||--o{ BATCH_ITEM : "is imported as"
    CUSTOMER ||--o{ SALE : "makes"
    EMPLOYEE ||--o{ SALE : "records"
    SALE ||--|{ SALE_ITEM : "has"
    BATCH_ITEM ||--o{ SALE_ITEM : "is sold in"
    SALE ||--o{ PAYMENT : "is paid by"
    CUSTOMER ||--o{ CLINIC_JOB : "brings"
    EMPLOYEE ||--o{ CLINIC_JOB : "works on"
    CLINIC_JOB ||--|{ CLINIC_JOB_SERVICE : "includes"
    CLINIC_SERVICE ||--o{ CLINIC_JOB_SERVICE : "is done in"
    CLINIC_JOB ||--o{ PAYMENT : "is paid by"
    EMPLOYEE ||--o{ PAYMENT : "receives"

    COUNTRY {
        char country_code PK
        varchar country_name
    }
    SUPPLIER {
        int supplier_id PK
        varchar supplier_name
        char country_code FK
    }
    CATEGORY {
        int category_id PK
        varchar category_name
        enum item_kind
    }
    PRODUCT {
        int product_id PK
        varchar product_code UK
        varchar product_name
        int category_id FK
        enum item_condition
        varchar tire_size
        varchar part_number
        int reorder_level
    }
    IMPORT_BATCH {
        int batch_id PK
        varchar batch_no UK
        int supplier_id FK
        date date_received
        decimal shipping_cost
        int received_by FK
    }
    BATCH_ITEM {
        int batch_item_id PK
        int batch_id FK
        int product_id FK
        int quantity_received
        int quantity_in_stock
        decimal unit_cost
        decimal resale_price
    }
    CUSTOMER {
        int customer_id PK
        enum customer_type
        varchar customer_name
        varchar tin
        decimal credit_limit
    }
    SALE {
        int sale_id PK
        int customer_id FK
        int employee_id FK
        datetime sale_date
        enum payment_terms
        date due_date
    }
    SALE_ITEM {
        int sale_item_id PK
        int sale_id FK
        int batch_item_id FK
        int quantity
        decimal unit_price
    }
    PAYMENT {
        int payment_id PK
        int sale_id FK
        int job_id FK
        decimal amount
        enum method
    }
    CLINIC_JOB {
        int job_id PK
        int customer_id FK
        varchar vehicle_reg
        enum status
        int technician_id FK
    }
    CLINIC_SERVICE {
        int service_id PK
        varchar service_name
        decimal standard_charge
    }
    CLINIC_JOB_SERVICE {
        int job_id PK
        int service_id PK
        int quantity
        decimal charge
    }
    EMPLOYEE {
        int employee_id PK
        varchar full_name
        enum role
        varchar username UK
        char password_hash
    }
```

**How to read the crow's-foot symbols:** `||` means *exactly one*, `o{` means *zero or many* and `|{` means *one or many*.
For example, `SALE ||--|{ SALE_ITEM` reads as "one sale has one or many sale items, and each sale item belongs to exactly one sale".

### 7.1 Key design decisions (be ready to explain these)

1. **`product` is separate from `batch_item`.** A product, such as "Pirelli P1 195/65R15", is *what* we sell. A batch item is *one consignment* of it, with **its own unit cost**. The same tire bought from Italy in November and from Kenya in December can cost different amounts, so cost belongs to the batch and not to the product.
2. **`sale_item` points at `batch_item`, not at `product`.** This tells us exactly which batch each sold tire came from, which gives an **accurate profit** per sale (`unit_price − unit_cost`).
3. **`payment` is a separate table.** A credit sale can be paid in several parts, and each part is one row. *Balance = total − sum(payments)*. A `CHECK` constraint makes each payment belong to **either** a sale **or** a clinic job, never both.
4. **`clinic_job_service` is a junction table.** It resolves the **many-to-many** relationship: one job can include many services, and one service is done on many jobs. It uses a **composite primary key** `(job_id, service_id)`.
5. **`country` is its own table** instead of free text in `supplier`. "Japan", "japan" and "JPN" would otherwise all mean the same country. This is normalisation.
6. **Tires vs spare parts.** Both live in `product`, and `category.item_kind` tells them apart. Tire-only data (`tire_size`) and part-only data (`part_number`) are nullable columns. *Alternative design:* two sub-type tables, `tire` and `spare_part`, each holding `product_id` as PK and FK. That is "specialisation/generalisation". We chose the simpler one-table design because the two types differ by only one column each.

## 8. Normalisation (from the black books to 3NF)

**Un-normalised (UNF): one page of the 4quire book**

| batch_no | supplier | country | date | items (product, size, qty, cost, price)… |
|---|---|---|---|---|
| AX-001 | Pirelli Export, Italy | Italy | 02/11 | P1 195/65R15 ×40 @210,000 → 290,000; Scorpion 265/70R16 ×12 @520,000 → 690,000 |

The items are a **repeating group**: many values crammed into one cell.

**1NF: remove repeating groups (one value per cell, one row per item)**

| batch_no | supplier_name | country | date | product_name | tire_size | qty | unit_cost | resale_price |
|---|---|---|---|---|---|---|---|---|
| AX-001 | Pirelli Export | Italy | 02/11 | P1 | 195/65R15 | 40 | 210000 | 290000 |
| AX-001 | Pirelli Export | Italy | 02/11 | Scorpion | 265/70R16 | 12 | 520000 | 690000 |

The primary key is now the composite `(batch_no, product_name)`.

**2NF: remove partial dependencies** (columns that depend on only *part* of the composite key)

- `supplier_name`, `country` and `date` depend only on `batch_no` → **`import_batch`**
- `tire_size` depends only on the product → **`product`**
- `qty`, `unit_cost` and `resale_price` depend on the *whole* key → **`batch_item`**

**3NF: remove transitive dependencies** (non-key → non-key)

- In `import_batch`, `country` depends on `supplier`, not on `batch_no` (batch → supplier → country). Move it to **`supplier`**, and then to **`country`** with a code.
- A product's category kind (tire or part) depends on its category → **`category`** table.

The result is the tables in `01_schema.sql`. Every non-key column depends on *"the key, the whole key and nothing but the key"*.

> **Deliberate denormalisation:** `batch_item.quantity_in_stock` could be calculated as `quantity_received − SUM(sold)`. We store it for speed, and **triggers** keep it correct automatically. Say this if you are asked.

## 9. Data dictionary (main tables)

| Table | Column | Type | Constraint | Meaning |
|---|---|---|---|---|
| product | product_id | INT | PK, auto | Internal id |
| | product_code | VARCHAR(30) | UNIQUE, NOT NULL | Shop code e.g. TYR-0001 |
| | category_id | INT | FK → category | Tire or part category |
| | item_condition | ENUM('NEW','USED') | NOT NULL | New or used (ex-Japan) |
| | tire_size | VARCHAR(20) | NULL for parts | e.g. 195/65R15 |
| | reorder_level | INT | CHECK ≥ 0 | Warn when stock ≤ this |
| import_batch | batch_no | VARCHAR(30) | UNIQUE | Shipping/consignment ref |
| | supplier_id | INT | FK → supplier | Who sent it |
| | shipping_cost | DECIMAL(14,2) | CHECK ≥ 0 | Freight + URA clearing |
| batch_item | quantity_received | INT | CHECK > 0 | Units that arrived |
| | quantity_in_stock | INT | CHECK 0..received | Units left (trigger-maintained) |
| | unit_cost | DECIMAL(14,2) | CHECK ≥ 0 | Cost per unit (UGX) |
| | resale_price | DECIMAL(14,2) | CHECK ≥ 0 | Planned selling price |
| customer | customer_type | ENUM | NOT NULL | INDIVIDUAL / ORGANIZATION |
| | tin | VARCHAR(20) | NULL | URA tax number |
| | credit_limit | DECIMAL(14,2) | CHECK ≥ 0 | Maximum debt allowed |
| sale | payment_terms | ENUM('CASH','CREDIT') | NOT NULL | Cash or deferred |
| | due_date | DATE | required if CREDIT (CHECK) | When the debt must be paid |
| sale_item | quantity | INT | CHECK > 0; trigger checks stock | Units sold |
| | unit_price | DECIMAL(14,2) | CHECK ≥ 0 | Price actually charged |
| payment | sale_id / job_id | INT | exactly one NOT NULL (CHECK) | What is being paid |
| | method | ENUM | NOT NULL | CASH / MOBILE_MONEY / BANK / CHEQUE |
| clinic_job | status | ENUM | default RECEIVED | RECEIVED → IN_PROGRESS → COMPLETED → COLLECTED |
| employee | password_hash | CHAR(64) | NOT NULL | SHA-256, never the plain password |

## 10. Database objects beyond tables

| Object | Name | Purpose |
|---|---|---|
| Trigger | `trg_batch_item_before_insert` | New batch line: in-stock = received |
| Trigger | `trg_sale_item_before_insert` | **Refuses** a sale line if stock is too low (`SIGNAL SQLSTATE '45000'`) |
| Trigger | `trg_sale_item_after_insert` | Reduces stock after a sale |
| Trigger | `trg_sale_item_after_delete` | Returns stock if a sale line is deleted |
| View | `v_stock` | Stock per product + REORDER flag |
| View | `v_sale_summary` | Each sale with total, paid |
| View | `v_job_summary` | Each clinic job with total, paid |
| View | `v_debtors` | Customers who owe, and how much is overdue |
| View | `v_sale_profit` | Revenue, cost, profit per sold line |
| Procedure | `sp_daily_report(date)` | One-line summary of a day |
| Indexes | `idx_sale_date`, … | Faster searches |

## 11. System architecture (Java side)

```mermaid
flowchart LR
    U[User] --> UI["UI layer<br/>(Swing panels: SalesPanel,<br/>ClinicPanel, ...)"]
    UI --> DAO["DAO layer<br/>(SaleDao, ClinicDao, ...)<br/>all SQL lives here"]
    DAO --> DB["Database class<br/>(JDBC connection)"]
    DB --> MY[(MySQL / MariaDB<br/>autoxpress_db)]
    UI -. uses .-> M["Model<br/>(Item, Line, Employee,<br/>Session, Choice)"]
    DAO -. uses .-> M
```

This is a **3-layer architecture**:

- **Presentation (UI):** what the user sees. It holds no SQL.
- **Data access (DAO):** one class per business area, and it holds all the SQL.
- **Database:** stores the data and enforces the rules.

## 12. Testing (test cases you can demonstrate)

| # | Test | Steps | Expected result | Result |
|---|---|---|---|---|
| T1 | Valid login | admin / admin123 | Main window, all tabs | Pass |
| T2 | Invalid login | admin / wrong | "Wrong username or password" | Pass |
| T3 | Role access | log in as clinic / clinic123 | No Sales, Imports, Admin tabs | Pass |
| T4 | Receive batch | New batch with 2 lines → Save | Batch listed; product stock goes up | Pass |
| T5 | Cash sale | Add 2 items, CASH, Save | Receipt shown; stock goes down | Pass |
| T6 | Oversell | Sell 10 of an item with 4 in stock | Refused: "Only 4 in stock" (and by DB trigger) | Pass |
| T7 | Credit without due date | SQL insert with CREDIT and no date | `CHECK chk_sale_due` error | Pass |
| T8 | Walk-in on credit | Walk-in + CREDIT | Refused | Pass |
| T9 | Credit limit | Credit sale above limit | Warning asks to confirm | Pass |
| T10 | Part payment | Pay 100,000 of a 900,000 debt | Balance 800,000; debtor still listed | Pass |
| T11 | Overpayment | Pay more than the balance | Refused | Pass |
| T12 | Delete used record | Delete a customer with sales | "Record is used elsewhere" (FK 1451) | Pass |
| T13 | Clinic job | New job, 2 services, set COMPLETED | Date out filled; shows in Payments | Pass |
| T14 | Reports | Each report, Export CSV | Opens in Excel | Pass |
| T15 | Transaction | Sale where the 2nd line fails | Nothing saved (rollback) | Pass |

## 13. Limitations and future improvements

- Use **BCrypt** instead of SHA-256 for passwords (it adds salt and is slow by design).
- Add **VAT/EFRIS** integration with URA for e-receipts.
- Add SMS reminders to debtors (e.g. through Africa's Talking).
- Spread the shipping cost into each unit's *landed cost*.
- Build a web or mobile version for the clinic.
- Add an audit log table that records who changed what and when.
