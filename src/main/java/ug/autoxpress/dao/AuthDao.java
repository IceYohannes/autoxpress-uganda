package ug.autoxpress.dao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;
import ug.autoxpress.model.Employee;

/** Login and employee (user account) management. */
public final class AuthDao {

    private AuthDao() { }

    /** Passwords are never stored. We store SHA-256("username:password") as 64 hex characters. */
    public static String hash(String username, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((username + ":" + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Returns the employee if username + password are right, otherwise null. */
    public static Employee login(String username, String password) throws SQLException {
        String sql = "SELECT employee_id, full_name, role FROM employee "
                   + "WHERE username = ? AND password_hash = ? AND is_active = TRUE";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            Database.bind(ps, username, hash(username, password));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Employee(rs.getInt(1), rs.getString(2), rs.getString(3));
                }
                return null;
            }
        }
    }

    public static DefaultTableModel list() throws SQLException {
        return Database.query("SELECT employee_id AS ID, full_name AS Name, phone AS Phone, role AS Role, "
                + "username AS Username, IF(is_active, 'Yes', 'No') AS Active FROM employee ORDER BY full_name");
    }

    public static void insert(String name, String phone, String role, String username, String password)
            throws SQLException {
        Database.update("INSERT INTO employee (full_name, phone, role, username, password_hash) VALUES (?,?,?,?,?)",
                name, phone, role, username, hash(username, password));
    }

    public static void update(int id, String name, String phone, String role) throws SQLException {
        Database.update("UPDATE employee SET full_name = ?, phone = ?, role = ? WHERE employee_id = ?",
                name, phone, role, id);
    }

    public static void resetPassword(int id, String username, String newPassword) throws SQLException {
        Database.update("UPDATE employee SET password_hash = ? WHERE employee_id = ?",
                hash(username, newPassword), id);
    }

    /** We never delete employees (their name is on old sales); we deactivate them instead. */
    public static void setActive(int id, boolean active) throws SQLException {
        Database.update("UPDATE employee SET is_active = ? WHERE employee_id = ?", active, id);
    }
}
