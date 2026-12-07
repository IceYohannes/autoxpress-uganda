package ug.autoxpress.dao;

import java.sql.SQLException;
import java.util.List;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;
import ug.autoxpress.model.Item;

/** The product catalogue (tires and spare parts) and stock levels. */
public final class ProductDao {

    private ProductDao() { }

    /** Reads the v_stock VIEW, so every product comes with its current stock. */
    public static DefaultTableModel list(String search) throws SQLException {
        String like = "%" + search + "%";
        return Database.query(
            "SELECT product_id AS ID, product_code AS Code, product_name AS Product, category_name AS Category, "
          + "brand AS Brand, item_condition AS `Condition`, tire_size AS `Tire size`, part_number AS `Part no`, "
          + "vehicle_fit AS `Fits`, in_stock AS `In stock`, reorder_level AS `Reorder at`, stock_status AS Status "
          + "FROM v_stock WHERE product_code LIKE ? OR product_name LIKE ? OR brand LIKE ? "
          + "OR tire_size LIKE ? OR vehicle_fit LIKE ? ORDER BY product_code",
            like, like, like, like, like);
    }

    public static List<Item> categories() throws SQLException {
        return Database.items("SELECT category_id, CONCAT(category_name, ' [', item_kind, ']') "
                + "FROM category ORDER BY item_kind DESC, category_name");
    }

    public static List<Item> items() throws SQLException {
        return Database.items("SELECT product_id, CONCAT(product_code, '  ', product_name, "
                + "IFNULL(CONCAT('  ', tire_size), ''), '  (', item_condition, ')') FROM product ORDER BY product_code");
    }

    public static void insert(String code, String name, int categoryId, String brand, String condition,
                              String tireSize, String partNo, String fits, int reorder) throws SQLException {
        Database.update("INSERT INTO product (product_code, product_name, category_id, brand, item_condition, "
                + "tire_size, part_number, vehicle_fit, reorder_level) VALUES (?,?,?,?,?,?,?,?,?)",
                code, name, categoryId, brand, condition, tireSize, partNo, fits, reorder);
    }

    public static void update(int id, String code, String name, int categoryId, String brand, String condition,
                              String tireSize, String partNo, String fits, int reorder) throws SQLException {
        Database.update("UPDATE product SET product_code=?, product_name=?, category_id=?, brand=?, "
                + "item_condition=?, tire_size=?, part_number=?, vehicle_fit=?, reorder_level=? WHERE product_id=?",
                code, name, categoryId, brand, condition, tireSize, partNo, fits, reorder, id);
    }

    /** Fails if the product appears in any batch (foreign key) -- history must not be lost. */
    public static void delete(int id) throws SQLException {
        Database.update("DELETE FROM product WHERE product_id = ?", id);
    }

    public static int categoryOf(int productId) throws SQLException {
        return ((Number) Database.scalar("SELECT category_id FROM product WHERE product_id = ?", productId)).intValue();
    }

    public static void addCategory(String name, String kind) throws SQLException {
        Database.update("INSERT INTO category (category_name, item_kind) VALUES (?, ?)", name, kind);
    }
}
