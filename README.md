# AutoXpress Uganda Limited: Tire & Spare Parts Management System

A relational database (MySQL) with a Java desktop interface (Swing + JDBC). It digitalises the three black books of AutoXpress Uganda Ltd, Kisenyi, Kampala:

| Black book | Replaced by |
|---|---|
| '4quire' import book (batches, unit cost, resale price) | **Imports** tab → `import_batch`, `batch_item` |
| Sales book (cash and deferred) | **Sales** + **Payments & Debtors** tabs → `sale`, `sale_item`, `payment` |
| Tire clinic book | **Tire Clinic** tab → `clinic_job`, `clinic_job_service` |

![Dashboard](docs/screenshots/01_Dashboard.png)

## What to read

1. **This README**: get it running.
2. [`docs/1_SYSTEM_ANALYSIS_AND_DESIGN.md`](docs/1_SYSTEM_ANALYSIS_AND_DESIGN.md): the analysis, ERD, normalisation, data dictionary and test cases (your *report*).
3. [`docs/2_STUDY_GUIDE.md`](docs/2_STUDY_GUIDE.md): learn every concept and every file from zero.
4. [`docs/3_ASSESSMENT_PREP.md`](docs/3_ASSESSMENT_PREP.md): study plan, demo script, model answers and practice modifications.

## Folder structure

```
autoxpress-uganda/
├── database/
│   ├── 01_schema.sql            ← tables, constraints, triggers, views, procedure
│   ├── 02_seed_data.sql         ← demo data + the 4 logins
│   └── 03_practice_queries.sql  ← report queries to practise
├── src/main/java/ug/autoxpress/
│   ├── App.java                 ← main(): START HERE
│   ├── db/Database.java         ← JDBC connection + helpers
│   ├── dao/                     ← all SQL (one class per area)
│   ├── model/                   ← small data classes
│   └── ui/                      ← all windows / tabs (Swing)
├── src/main/resources/db.properties  ← database URL, user, password
├── docs/                        ← analysis & design, study guide, assessment prep, screenshots
└── pom.xml                      ← Maven build file (downloads the MySQL driver)
```

## Setting it up on Windows (XAMPP + NetBeans)

### 1. Install the tools (once)
- **XAMPP** (gives you MySQL/MariaDB + phpMyAdmin): https://www.apachefriends.org
- **JDK 17 or newer** (e.g. Eclipse Temurin 21): https://adoptium.net
- **Apache NetBeans** (it includes Maven): https://netbeans.apache.org. IntelliJ IDEA Community also works.

### 2. Create the database
1. Open the **XAMPP Control Panel** → click **Start** next to **MySQL** (and Apache, for phpMyAdmin).
2. Open http://localhost/phpmyadmin → **Import** tab → choose `database/01_schema.sql` → **Go**.
3. **Import** again → `database/02_seed_data.sql` → **Go**.
4. You should now see the database `autoxpress_db` with 14 tables and 5 views on the left.

*(Command-line alternative:* `mysql -u root < database/01_schema.sql` *then* `mysql -u root < database/02_seed_data.sql`.)

### 3. Check the connection settings
Open `src/main/resources/db.properties`. The defaults suit XAMPP (user `root`, empty password). If your MySQL root user has a password, type it after `db.password=`.

### 4. Run the program
- **NetBeans:** File → Open Project → choose the `autoxpress-uganda` folder (it's recognised as a Maven project) → right-click the project → **Run** → if asked for the main class, choose `ug.autoxpress.App`. The first build needs internet to download the MySQL driver.
- **Command line:** `mvn package`, then `java -jar target/autoxpress-system-1.0.jar`

### 5. Log in

| Username | Password | Role | Sees |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | everything |
| `sales` | `sales123` | SALES | Sales, Customers, Payments, Products, Reports |
| `store` | `store123` | STORE | Imports, Suppliers, Products, Reports |
| `clinic` | `clinic123` | CLINIC | Tire Clinic, Customers, Payments, Reports |

## Features
- Login with SHA-256-hashed passwords and role-based tabs
- **Imports (4quire book):** receive a batch with many lines; stock goes up automatically
- **Sales:** cart with many items, cash or credit (deferred), credit-limit check and printable receipt; stock goes down automatically
- **Overselling is impossible:** the Java code checks first, and a database trigger is the final guard
- **Payments & Debtors:** part payments by cash, mobile money, bank or cheque; overdue amounts shown
- **Tire Clinic:** job cards, services from a price list, status RECEIVED → IN_PROGRESS → COMPLETED → COLLECTED
- **Reports:** stock, re-order list, imports register, imports by country, sales book, profit per item or product, debtors, clinic book, payments, and a daily summary (stored procedure). Each can be printed or exported to CSV/Excel.
- **Admin:** user accounts and the clinic price list

## Database at a glance
14 tables in 3NF · primary, foreign, unique and CHECK constraints · 4 triggers · 5 views · 1 stored procedure · indexes. Tested on MariaDB 10.11 (the engine XAMPP uses) and written to also run on MySQL 8.

## Screenshots
See [`docs/screenshots/`](docs/screenshots/): login, dashboard, sales, customers, payments, clinic, products, imports, suppliers, reports and admin.
