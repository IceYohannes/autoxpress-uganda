package ug.autoxpress.dao;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;

/** Reports and dashboard figures. Most reports read the VIEWS created in 01_schema.sql. */
public final class ReportDao {

    private ReportDao() { }

    /** Report name -> SQL. Every SQL takes two dates (from, to), even if it does not use them. */
    public static final Map<String, String> REPORTS = new LinkedHashMap<>();

    static {
        REPORTS.put("Stock levels (all products)",
            "SELECT product_code AS Code, product_name AS Product, category_name AS Category, brand AS Brand, "
          + "item_condition AS `Condition`, tire_size AS `Tire size`, in_stock AS `In stock`, "
          + "reorder_level AS `Reorder at`, stock_status AS Status FROM v_stock "
          + "WHERE ? IS NOT NULL AND ? IS NOT NULL ORDER BY product_code");
        REPORTS.put("Re-order list (low stock)",
            "SELECT product_code AS Code, product_name AS Product, brand AS Brand, in_stock AS `In stock`, "
          + "reorder_level AS `Reorder at` FROM v_stock WHERE stock_status = 'REORDER' "
          + "AND ? IS NOT NULL AND ? IS NOT NULL ORDER BY in_stock");
        REPORTS.put("Imports register (4quire book)",
            "SELECT ib.batch_no AS `Batch no`, ib.date_received AS Received, s.supplier_name AS Supplier, "
          + "co.country_name AS Country, p.product_name AS Product, bi.quantity_received AS Qty, "
          + "bi.unit_cost AS `Unit cost`, bi.resale_price AS `Resale price`, "
          + "bi.quantity_received * bi.unit_cost AS `Line cost`, bi.quantity_in_stock AS `Still in stock` "
          + "FROM batch_item bi JOIN import_batch ib ON ib.batch_id = bi.batch_id "
          + "JOIN supplier s ON s.supplier_id = ib.supplier_id JOIN country co ON co.country_code = s.country_code "
          + "JOIN product p ON p.product_id = bi.product_id WHERE ib.date_received BETWEEN ? AND ? "
          + "ORDER BY ib.date_received, ib.batch_no");
        REPORTS.put("Imports by country",
            "SELECT co.country_name AS Country, COUNT(DISTINCT ib.batch_id) AS Batches, "
          + "SUM(bi.quantity_received) AS Units, SUM(bi.quantity_received * bi.unit_cost) AS `Goods cost` "
          + "FROM import_batch ib JOIN supplier s ON s.supplier_id = ib.supplier_id "
          + "JOIN country co ON co.country_code = s.country_code JOIN batch_item bi ON bi.batch_id = ib.batch_id "
          + "WHERE ib.date_received BETWEEN ? AND ? GROUP BY co.country_name ORDER BY `Goods cost` DESC");
        REPORTS.put("Sales book",
            "SELECT sale_id AS `Receipt no`, sale_date AS Date, customer_name AS Customer, payment_terms AS Terms, "
          + "total_amount AS Total, amount_paid AS Paid, total_amount - amount_paid AS Balance, sold_by AS `Sold by` "
          + "FROM v_sale_summary WHERE DATE(sale_date) BETWEEN ? AND ? ORDER BY sale_date");
        REPORTS.put("Profit per item sold",
            "SELECT sale_id AS `Receipt no`, DATE(sale_date) AS Date, product_name AS Product, batch_no AS Batch, "
          + "quantity AS Qty, unit_price AS `Unit price`, unit_cost AS `Unit cost`, revenue AS Revenue, "
          + "cost AS Cost, profit AS Profit FROM v_sale_profit WHERE DATE(sale_date) BETWEEN ? AND ? "
          + "ORDER BY sale_date");
        REPORTS.put("Profit per product",
            "SELECT product_code AS Code, product_name AS Product, SUM(quantity) AS `Units sold`, "
          + "SUM(revenue) AS Revenue, SUM(cost) AS Cost, SUM(profit) AS Profit FROM v_sale_profit "
          + "WHERE DATE(sale_date) BETWEEN ? AND ? GROUP BY product_code, product_name ORDER BY Profit DESC");
        REPORTS.put("Debtors (money owed to us)",
            "SELECT customer_name AS Customer, customer_type AS Type, phone AS Phone, credit_limit AS `Credit limit`, "
          + "balance_owed AS Owes, overdue AS Overdue FROM v_debtors "
          + "WHERE ? IS NOT NULL AND ? IS NOT NULL ORDER BY balance_owed DESC");
        REPORTS.put("Tire clinic book",
            "SELECT job_id AS `Job no`, date_in AS `Date in`, customer_name AS Customer, vehicle_reg AS `Reg no`, "
          + "tire_details AS Tire, status AS Status, technician AS Technician, total_amount AS Charge, "
          + "amount_paid AS Paid FROM v_job_summary WHERE DATE(date_in) BETWEEN ? AND ? ORDER BY date_in");
        REPORTS.put("Payments received",
            "SELECT p.payment_date AS Date, IF(p.sale_id IS NULL, CONCAT('Clinic job ', p.job_id), "
          + "CONCAT('Sale ', p.sale_id)) AS `For`, p.amount AS Amount, p.method AS Method, p.reference AS Reference, "
          + "e.full_name AS `Received by` FROM payment p JOIN employee e ON e.employee_id = p.received_by "
          + "WHERE DATE(p.payment_date) BETWEEN ? AND ? ORDER BY p.payment_date");
    }

    public static DefaultTableModel run(String reportName, LocalDate from, LocalDate to) throws SQLException {
        return Database.query(REPORTS.get(reportName), from, to);
    }

    /**
     * Calls the STORED PROCEDURE sp_daily_report for one day.
     * (A plain PreparedStatement can CALL a procedure that only has IN parameters. A CallableStatement
     *  would also work, but needs extra MySQL privileges when you do not log in as root.)
     */
    public static DefaultTableModel daily(LocalDate day) throws SQLException {
        return Database.query("CALL sp_daily_report(?)", day);
    }

    // ---- dashboard figures ----

    public static BigDecimal salesToday() throws SQLException {
        return money("SELECT COALESCE(SUM(total_amount), 0) FROM v_sale_summary WHERE DATE(sale_date) = CURRENT_DATE");
    }

    public static BigDecimal cashToday() throws SQLException {
        return money("SELECT COALESCE(SUM(amount), 0) FROM payment WHERE DATE(payment_date) = CURRENT_DATE");
    }

    public static BigDecimal profitThisMonth() throws SQLException {
        return money("SELECT COALESCE(SUM(profit), 0) FROM v_sale_profit "
                + "WHERE DATE_FORMAT(sale_date, '%Y-%m') = DATE_FORMAT(CURRENT_DATE, '%Y-%m')");
    }

    public static BigDecimal totalOwed() throws SQLException {
        return money("SELECT COALESCE(SUM(balance_owed), 0) FROM v_debtors");
    }

    public static BigDecimal overdue() throws SQLException {
        return money("SELECT COALESCE(SUM(overdue), 0) FROM v_debtors");
    }

    public static int count(String sql) throws SQLException {
        return ((Number) Database.scalar(sql)).intValue();
    }

    private static BigDecimal money(String sql) throws SQLException {
        return new BigDecimal(Database.scalar(sql).toString());
    }
}
