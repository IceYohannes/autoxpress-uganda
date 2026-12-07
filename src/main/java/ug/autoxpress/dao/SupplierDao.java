package ug.autoxpress.dao;

import java.sql.SQLException;
import java.util.List;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;
import ug.autoxpress.model.Item;

/** Suppliers (Italy, Germany, Japan, Kenya, China...). */
public final class SupplierDao {

    private SupplierDao() { }

    public static DefaultTableModel list() throws SQLException {
        return Database.query(
            "SELECT s.supplier_id AS ID, s.supplier_name AS Supplier, c.country_name AS Country, "
          + "s.phone AS Phone, s.email AS Email, s.address AS Address "
          + "FROM supplier s JOIN country c ON c.country_code = s.country_code ORDER BY s.supplier_name");
    }

    /** Countries for the drop-down, as text like "JP - Japan" (the first 2 letters are the code). */
    public static List<String> countries() throws SQLException {
        return Database.strings("SELECT CONCAT(country_code, ' - ', country_name) FROM country ORDER BY country_name");
    }

    public static List<Item> items() throws SQLException {
        return Database.items("SELECT supplier_id, CONCAT(supplier_name, ' (', country_code, ')') "
                + "FROM supplier ORDER BY supplier_name");
    }

    public static void insert(String name, String countryCode, String phone, String email, String address)
            throws SQLException {
        Database.update("INSERT INTO supplier (supplier_name, country_code, phone, email, address) VALUES (?,?,?,?,?)",
                name, countryCode, phone, email, address);
    }

    public static void update(int id, String name, String countryCode, String phone, String email, String address)
            throws SQLException {
        Database.update("UPDATE supplier SET supplier_name=?, country_code=?, phone=?, email=?, address=? "
                + "WHERE supplier_id=?", name, countryCode, phone, email, address, id);
    }

    /** Fails (foreign key error) if the supplier already has batches -- which is what we want. */
    public static void delete(int id) throws SQLException {
        Database.update("DELETE FROM supplier WHERE supplier_id = ?", id);
    }

    public static void addCountry(String code, String name) throws SQLException {
        Database.update("INSERT INTO country (country_code, country_name) VALUES (?, ?)", code, name);
    }
}
