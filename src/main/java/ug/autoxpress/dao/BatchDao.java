package ug.autoxpress.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;
import ug.autoxpress.model.Line;

/** The digital '4quire' book: imported batches and their lines. */
public final class BatchDao {

    private BatchDao() { }

    public static DefaultTableModel list() throws SQLException {
        return Database.query(
            "SELECT ib.batch_id AS ID, ib.batch_no AS `Batch no`, ib.date_received AS Received, "
          + "s.supplier_name AS Supplier, s.country_code AS `From`, ib.invoice_ref AS Invoice, "
          + "(SELECT SUM(bi.quantity_received * bi.unit_cost) FROM batch_item bi WHERE bi.batch_id = ib.batch_id) "
          + "   AS `Goods cost`, ib.shipping_cost AS Shipping, e.full_name AS `Received by`, ib.notes AS Notes "
          + "FROM import_batch ib JOIN supplier s ON s.supplier_id = ib.supplier_id "
          + "JOIN employee e ON e.employee_id = ib.received_by ORDER BY ib.date_received DESC, ib.batch_id DESC");
    }

    public static DefaultTableModel lines(int batchId) throws SQLException {
        return Database.query(
            "SELECT p.product_code AS Code, p.product_name AS Product, p.item_condition AS `Condition`, "
          + "bi.quantity_received AS Received, bi.quantity_in_stock AS `In stock`, bi.unit_cost AS `Unit cost`, "
          + "bi.resale_price AS `Resale price`, bi.resale_price - bi.unit_cost AS `Margin/unit` "
          + "FROM batch_item bi JOIN product p ON p.product_id = bi.product_id "
          + "WHERE bi.batch_id = ? ORDER BY p.product_code", batchId);
    }

    /**
     * Saves a batch AND all its lines as ONE TRANSACTION:
     * either everything is saved, or (if anything fails) nothing is saved.
     * Each Line holds: id = product_id, quantity, price = unit cost, extra = resale price.
     */
    public static int save(String batchNo, int supplierId, LocalDate received, String invoice,
                           java.math.BigDecimal shipping, String notes, int employeeId, List<Line> lines)
            throws SQLException {
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);                       // start the transaction
            try {
                int batchId;
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO import_batch (batch_no, supplier_id, date_received, invoice_ref, "
                      + "shipping_cost, received_by, notes) VALUES (?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    Database.bind(ps, batchNo, supplierId, received, invoice, shipping, employeeId, notes);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        batchId = keys.getInt(1);           // the new AUTO_INCREMENT id
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO batch_item (batch_id, product_id, quantity_received, quantity_in_stock, "
                      + "unit_cost, resale_price) VALUES (?,?,?,?,?,?)")) {
                    for (Line l : lines) {
                        // quantity_in_stock is overwritten by the trigger; we pass the same value anyway
                        Database.bind(ps, batchId, l.id(), l.quantity(), l.quantity(), l.price(), l.extra());
                        ps.addBatch();                      // queue the insert...
                    }
                    ps.executeBatch();                      // ...and send them all at once
                }
                con.commit();                               // make it permanent
                return batchId;
            } catch (SQLException e) {
                con.rollback();                             // undo everything
                throw e;
            }
        }
    }

    /** Deleting a batch is only allowed if nothing from it has been sold yet. */
    public static void delete(int batchId) throws SQLException {
        Object sold = Database.scalar("SELECT COUNT(*) FROM sale_item si JOIN batch_item bi "
                + "ON bi.batch_item_id = si.batch_item_id WHERE bi.batch_id = ?", batchId);
        if (((Number) sold).intValue() > 0) {
            throw new SQLException("Items from this batch have already been sold; it cannot be deleted.");
        }
        Database.update("DELETE FROM import_batch WHERE batch_id = ?", batchId);  // lines go too (CASCADE)
    }
}
