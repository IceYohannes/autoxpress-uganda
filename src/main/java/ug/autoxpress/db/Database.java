package ug.autoxpress.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Vector;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.model.Item;

/**
 * The ONLY class that knows how to connect to MySQL.
 *
 * Every other class asks this one for a Connection, or uses its small helper
 * methods to run SQL. All SQL is run with PreparedStatement and '?' placeholders,
 * which protects against SQL injection.
 */
public final class Database {

    private static final String url;
    private static final String user;
    private static final String password;

    // A "static block" runs once, the first time the class is used: read db.properties.
    static {
        Properties p = new Properties();
        try (InputStream in = openSettings()) {
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read db.properties", e);
        }
        url = p.getProperty("db.url");
        user = p.getProperty("db.user");
        password = p.getProperty("db.password", "");
    }

    private Database() { } // no objects of this class: everything is static

    /** A db.properties file next to the program wins over the one built into the jar. */
    private static InputStream openSettings() throws IOException {
        Path local = Path.of("db.properties");
        if (Files.exists(local)) {
            return new FileInputStream(local.toFile());
        }
        InputStream in = Database.class.getResourceAsStream("/db.properties");
        if (in == null) {
            throw new IOException("db.properties not found");
        }
        return in;
    }

    /** Opens a new connection. Always close it (use try-with-resources). */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Puts the values into the '?' placeholders, in order. */
    public static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);   // JDBC counts placeholders from 1
        }
    }

    /** Runs a SELECT and returns the rows as a table model, ready to show in a JTable. */
    public static DefaultTableModel query(String sql, Object... params) throws SQLException {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return toTableModel(rs);
            }
        }
    }

    /** Converts a ResultSet (rows from the database) into a read-only table model. */
    public static DefaultTableModel toTableModel(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int cols = md.getColumnCount();
        Vector<String> names = new Vector<>();
        List<Class<?>> types = new ArrayList<>();
        for (int c = 1; c <= cols; c++) {
            names.add(md.getColumnLabel(c));
            types.add(classFor(md.getColumnClassName(c)));
        }
        Vector<Vector<Object>> rows = new Vector<>();
        while (rs.next()) {
            Vector<Object> row = new Vector<>();
            for (int c = 1; c <= cols; c++) {
                row.add(rs.getObject(c));
            }
            rows.add(row);
        }
        return new DefaultTableModel(rows, names) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
            @Override public Class<?> getColumnClass(int c) { return types.get(c); } // correct sorting
        };
    }

    private static Class<?> classFor(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            return Object.class;
        }
    }

    /** Runs INSERT / UPDATE / DELETE. Returns how many rows changed. */
    public static int update(String sql, Object... params) throws SQLException {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    /** Runs a SELECT that returns a single value (e.g. a COUNT or SUM). */
    public static Object scalar(String sql, Object... params) throws SQLException {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getObject(1) : null;
            }
        }
    }

    /** Runs a SELECT of one text column and returns the values as a list. */
    public static List<String> strings(String sql, Object... params) throws SQLException {
        List<String> list = new ArrayList<>();
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getString(1));
                }
            }
        }
        return list;
    }

    /** Runs a SELECT of (id, label) pairs, used to fill drop-down lists (JComboBox). */
    public static List<Item> items(String sql, Object... params) throws SQLException {
        List<Item> list = new ArrayList<>();
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Item(rs.getInt(1), rs.getString(2)));
                }
            }
        }
        return list;
    }
}
