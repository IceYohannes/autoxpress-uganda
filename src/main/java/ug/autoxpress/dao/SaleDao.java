package ug.autoxpress.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;
import ug.autoxpress.model.Choice;
import ug.autoxpress.model.Line;

/** The digital sales book. */
public final class SaleDao {

    private SaleDao() { }

    /** Every batch line that still has stock: this is what can be sold. Oldest batch first (FIFO). */
    public static List<Choice> stockChoices() throws SQLException {
        String sql = "SELECT bi.batch_item_id, CONCAT(p.product_code, '  ', p.product_name, "
                   + "IFNULL(CONCAT('  ', p.tire_size), ''), '  (', p.item_condition, ')  |  batch ', ib.batch_no, "
                   + "'  |  ', bi.quantity_in_stock, ' in stock'), bi.quantity_in_stock, bi.resale_price "
                   + "FROM batch_item bi JOIN product p ON p.product_id = bi.product_id "
                   + "JOIN import_batch ib ON ib.batch_id = bi.batch_id "
                   + "WHERE bi.quantity_in_stock > 0 ORDER BY p.product_code, ib.date_received";
        List<Choice> list = new ArrayList<>();
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Choice(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getBigDecimal(4)));
            }
        }
        return list;
    }

    /**
     * Saves a whole sale in ONE TRANSACTION: the sale header, every line, and the first payment.
     * The database trigger refuses a line if there is not enough stock; then everything is rolled back.
     * Each Line holds: id = batch_item_id, quantity, price = unit price charged.
     *
     * @return the new sale id (the receipt number)
     */
    public static int save(int customerId, int employeeId, String terms, LocalDate dueDate, String notes,
                           List<Line> lines, BigDecimal paidNow, String method, String reference)
            throws SQLException {
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);
            try {
                int saleId;
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO sale (customer_id, employee_id, sale_date, payment_terms, due_date, notes) "
                      + "VALUES (?, ?, NOW(), ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                    Database.bind(ps, customerId, employeeId, terms, dueDate, notes);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        saleId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO sale_item (sale_id, batch_item_id, quantity, unit_price) VALUES (?,?,?,?)")) {
                    for (Line l : lines) {
                        Database.bind(ps, saleId, l.id(), l.quantity(), l.price());
                        ps.executeUpdate();     // one at a time, so the stock trigger checks each line
                    }
                }
                if (paidNow.signum() > 0) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO payment (sale_id, amount, payment_date, method, reference, received_by) "
                          + "VALUES (?, ?, NOW(), ?, ?, ?)")) {
                        Database.bind(ps, saleId, paidNow, method, reference, employeeId);
                        ps.executeUpdate();
                    }
                }
                con.commit();
                return saleId;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public static DefaultTableModel history(LocalDate from, LocalDate to) throws SQLException {
        return Database.query(
            "SELECT sale_id AS `Receipt no`, sale_date AS Date, customer_name AS Customer, payment_terms AS Terms, "
          + "due_date AS `Due date`, total_amount AS Total, amount_paid AS Paid, "
          + "total_amount - amount_paid AS Balance, sold_by AS `Sold by` "
          + "FROM v_sale_summary WHERE DATE(sale_date) BETWEEN ? AND ? ORDER BY sale_date DESC", from, to);
    }

    public static DefaultTableModel lines(int saleId) throws SQLException {
        return Database.query(
            "SELECT p.product_code AS Code, p.product_name AS Product, ib.batch_no AS Batch, si.quantity AS Qty, "
          + "si.unit_price AS `Unit price`, si.quantity * si.unit_price AS Amount "
          + "FROM sale_item si JOIN batch_item bi ON bi.batch_item_id = si.batch_item_id "
          + "JOIN product p ON p.product_id = bi.product_id JOIN import_batch ib ON ib.batch_id = bi.batch_id "
          + "WHERE si.sale_id = ?", saleId);
    }

    /** Builds a plain-text receipt that can be shown and printed. */
    public static String receipt(int saleId) throws SQLException {
        StringBuilder r = new StringBuilder();
        r.append("        AUTOXPRESS UGANDA LIMITED\n")
         .append("      Kisenyi, Kampala - Tires & Spares\n")
         .append("==========================================\n");
        try (Connection con = Database.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT sale_date, customer_name, payment_terms, due_date, total_amount, amount_paid, sold_by "
                  + "FROM v_sale_summary WHERE sale_id = ?")) {
                Database.bind(ps, saleId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return "Sale not found";
                    }
                    r.append(String.format("Receipt no : %06d%n", saleId))
                     .append("Date       : ").append(rs.getTimestamp(1).toLocalDateTime().toString().replace('T', ' '))
                     .append("\nCustomer   : ").append(rs.getString(2))
                     .append("\nTerms      : ").append(rs.getString(3))
                     .append(rs.getDate(4) != null ? "  (due " + rs.getDate(4) + ")" : "")
                     .append("\nServed by  : ").append(rs.getString(7))
                     .append("\n------------------------------------------\n");
                    BigDecimal total = rs.getBigDecimal(5);
                    BigDecimal paid = rs.getBigDecimal(6);
                    try (PreparedStatement ps2 = con.prepareStatement(
                            "SELECT p.product_name, si.quantity, si.unit_price, si.quantity * si.unit_price "
                          + "FROM sale_item si JOIN batch_item bi ON bi.batch_item_id = si.batch_item_id "
                          + "JOIN product p ON p.product_id = bi.product_id WHERE si.sale_id = ?")) {
                        Database.bind(ps2, saleId);
                        try (ResultSet items = ps2.executeQuery()) {
                            while (items.next()) {
                                r.append(String.format("%-40.40s%n  %d x %,.0f %20s%n", items.getString(1),
                                        items.getInt(2), items.getBigDecimal(3),
                                        String.format("%,.0f", items.getBigDecimal(4))));
                            }
                        }
                    }
                    r.append("------------------------------------------\n")
                     .append(String.format("TOTAL (UGX)   %28s%n", String.format("%,.0f", total)))
                     .append(String.format("PAID          %28s%n", String.format("%,.0f", paid)))
                     .append(String.format("BALANCE       %28s%n", String.format("%,.0f", total.subtract(paid))))
                     .append("==========================================\n")
                     .append("   Thank you for choosing AutoXpress!\n");
                }
            }
        }
        return r.toString();
    }
}
