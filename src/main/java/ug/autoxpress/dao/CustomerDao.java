package ug.autoxpress.dao;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;
import ug.autoxpress.model.Item;

/** Customers: individuals and organisations. */
public final class CustomerDao {

    private CustomerDao() { }

    public static DefaultTableModel list(String search) throws SQLException {
        String like = "%" + search + "%";
        return Database.query(
            "SELECT c.customer_id AS ID, c.customer_type AS Type, c.customer_name AS Name, "
          + "c.contact_person AS `Contact person`, c.phone AS Phone, c.email AS Email, c.address AS Address, "
          + "c.tin AS TIN, c.credit_limit AS `Credit limit`, IFNULL(d.balance_owed, 0) AS `Owes`, "
          + "c.date_registered AS Registered "
          + "FROM customer c LEFT JOIN v_debtors d ON d.customer_id = c.customer_id "
          + "WHERE c.customer_name LIKE ? OR c.phone LIKE ? OR c.tin LIKE ? ORDER BY c.customer_name",
            like, like, like);
    }

    public static List<Item> items() throws SQLException {
        return Database.items("SELECT customer_id, CONCAT(customer_name, IFNULL(CONCAT('  -  ', phone), '')) "
                + "FROM customer ORDER BY customer_id = 1 DESC, customer_name");   // walk-in customer first
    }

    public static void insert(String type, String name, String contact, String phone, String email,
                              String address, String tin, BigDecimal creditLimit) throws SQLException {
        Database.update("INSERT INTO customer (customer_type, customer_name, contact_person, phone, email, "
                + "address, tin, credit_limit, date_registered) VALUES (?,?,?,?,?,?,?,?, CURRENT_DATE)",
                type, name, contact, phone, email, address, tin, creditLimit);
    }

    public static void update(int id, String type, String name, String contact, String phone, String email,
                              String address, String tin, BigDecimal creditLimit) throws SQLException {
        Database.update("UPDATE customer SET customer_type=?, customer_name=?, contact_person=?, phone=?, "
                + "email=?, address=?, tin=?, credit_limit=? WHERE customer_id=?",
                type, name, contact, phone, email, address, tin, creditLimit, id);
    }

    /** Fails (foreign key) if the customer has sales or clinic jobs. */
    public static void delete(int id) throws SQLException {
        Database.update("DELETE FROM customer WHERE customer_id = ?", id);
    }

    /** What the customer currently owes (0 if nothing). */
    public static BigDecimal balance(int customerId) throws SQLException {
        Object v = Database.scalar("SELECT balance_owed FROM v_debtors WHERE customer_id = ?", customerId);
        return v == null ? BigDecimal.ZERO : (BigDecimal) v;
    }

    public static BigDecimal creditLimit(int customerId) throws SQLException {
        return (BigDecimal) Database.scalar("SELECT credit_limit FROM customer WHERE customer_id = ?", customerId);
    }
}
