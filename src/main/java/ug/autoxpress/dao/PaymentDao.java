package ug.autoxpress.dao;

import java.math.BigDecimal;
import java.sql.SQLException;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;

/** Debtors and payments received (for deferred sales and clinic jobs). */
public final class PaymentDao {

    private PaymentDao() { }

    public static DefaultTableModel debtors() throws SQLException {
        return Database.query(
            "SELECT customer_id AS ID, customer_name AS Customer, customer_type AS Type, phone AS Phone, "
          + "credit_limit AS `Credit limit`, balance_owed AS Owes, overdue AS Overdue "
          + "FROM v_debtors ORDER BY overdue DESC, balance_owed DESC");
    }

    /** All unpaid sales and clinic jobs of one customer. Kind is 'SALE' or 'JOB'. */
    public static DefaultTableModel unpaid(int customerId) throws SQLException {
        return Database.query(
            "SELECT 'SALE' AS Kind, sale_id AS `No`, DATE(sale_date) AS Date, due_date AS `Due date`, "
          + "total_amount AS Total, amount_paid AS Paid, total_amount - amount_paid AS Balance "
          + "FROM v_sale_summary WHERE customer_id = ? AND total_amount > amount_paid "
          + "UNION ALL "
          + "SELECT 'JOB', job_id, DATE(date_in), DATE(date_in), total_amount, amount_paid, total_amount - amount_paid "
          + "FROM v_job_summary WHERE customer_id = ? AND status IN ('COMPLETED','COLLECTED') "
          + "AND total_amount > amount_paid ORDER BY 3", customerId, customerId);
    }

    /** Records money received against a sale (kind = SALE) or a clinic job (kind = JOB). */
    public static void record(String kind, int number, BigDecimal amount, String method, String reference,
                              int employeeId) throws SQLException {
        Integer saleId = kind.equals("SALE") ? number : null;
        Integer jobId = kind.equals("JOB") ? number : null;
        Database.update("INSERT INTO payment (sale_id, job_id, amount, payment_date, method, reference, received_by) "
                + "VALUES (?, ?, ?, NOW(), ?, ?, ?)", saleId, jobId, amount, method, reference, employeeId);
    }

    public static DefaultTableModel history(int customerId) throws SQLException {
        return Database.query(
            "SELECT p.payment_id AS ID, p.payment_date AS Date, "
          + "IF(p.sale_id IS NULL, CONCAT('Clinic job ', p.job_id), CONCAT('Sale ', p.sale_id)) AS `For`, "
          + "p.amount AS Amount, p.method AS Method, p.reference AS Reference, e.full_name AS `Received by` "
          + "FROM payment p JOIN employee e ON e.employee_id = p.received_by "
          + "LEFT JOIN sale s ON s.sale_id = p.sale_id LEFT JOIN clinic_job j ON j.job_id = p.job_id "
          + "WHERE s.customer_id = ? OR j.customer_id = ? ORDER BY p.payment_date DESC", customerId, customerId);
    }
}
