package ug.autoxpress.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.db.Database;
import ug.autoxpress.model.Choice;
import ug.autoxpress.model.Item;
import ug.autoxpress.model.Line;

/** The digital tire clinic book: repair jobs and the clinic price list. */
public final class ClinicDao {

    private ClinicDao() { }

    public static DefaultTableModel jobs(String statusFilter) throws SQLException {
        return Database.query(
            "SELECT job_id AS `Job no`, date_in AS `Date in`, customer_name AS Customer, vehicle_reg AS `Reg no`, "
          + "vehicle_make AS Vehicle, tire_details AS Tire, status AS Status, technician AS Technician, "
          + "payment_terms AS Terms, total_amount AS Total, amount_paid AS Paid, date_out AS `Date out` "
          + "FROM v_job_summary WHERE (? = 'ALL' OR status = ?) ORDER BY date_in DESC", statusFilter, statusFilter);
    }

    public static DefaultTableModel jobServices(int jobId) throws SQLException {
        return Database.query(
            "SELECT cs.service_name AS Service, js.quantity AS Qty, js.charge AS Charge, "
          + "js.quantity * js.charge AS Amount FROM clinic_job_service js "
          + "JOIN clinic_service cs ON cs.service_id = js.service_id WHERE js.job_id = ?", jobId);
    }

    public static List<Choice> serviceChoices() throws SQLException {
        List<Choice> list = new ArrayList<>();
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT service_id, service_name, standard_charge FROM clinic_service ORDER BY service_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Choice(rs.getInt(1), rs.getString(2), -1, rs.getBigDecimal(3)));
            }
        }
        return list;
    }

    public static List<Item> technicians() throws SQLException {
        return Database.items("SELECT employee_id, full_name FROM employee "
                + "WHERE is_active AND role IN ('CLINIC','ADMIN') ORDER BY full_name");
    }

    /** Saves a job and its services in ONE TRANSACTION. Each Line: id = service_id, quantity, price = charge. */
    public static int save(int customerId, String reg, String make, String tire, String problem,
                           Integer technicianId, String terms, List<Line> services) throws SQLException {
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);
            try {
                int jobId;
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO clinic_job (customer_id, vehicle_reg, vehicle_make, tire_details, problem, "
                      + "date_in, status, technician_id, payment_terms) VALUES (?,?,?,?,?, NOW(), 'RECEIVED', ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    Database.bind(ps, customerId, reg, make, tire, problem, technicianId, terms);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        jobId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO clinic_job_service (job_id, service_id, quantity, charge) VALUES (?,?,?,?)")) {
                    for (Line l : services) {
                        Database.bind(ps, jobId, l.id(), l.quantity(), l.price());
                        ps.executeUpdate();
                    }
                }
                con.commit();
                return jobId;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Adds one more service to an existing job (e.g. technician found a second puncture). */
    public static void addService(int jobId, int serviceId, int qty, BigDecimal charge) throws SQLException {
        Database.update("INSERT INTO clinic_job_service (job_id, service_id, quantity, charge) VALUES (?,?,?,?) "
                + "ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)", jobId, serviceId, qty, charge);
    }

    /** Moves a job along: RECEIVED -> IN_PROGRESS -> COMPLETED -> COLLECTED (or CANCELLED). */
    public static void setStatus(int jobId, String status) throws SQLException {
        boolean finished = status.equals("COMPLETED") || status.equals("COLLECTED");
        Database.update("UPDATE clinic_job SET status = ?, "
                + "date_out = CASE WHEN ? THEN COALESCE(date_out, NOW()) ELSE NULL END WHERE job_id = ?",
                status, finished, jobId);
    }

    // ---- clinic price list (admin) ----

    public static DefaultTableModel services() throws SQLException {
        return Database.query("SELECT service_id AS ID, service_name AS Service, standard_charge AS Charge "
                + "FROM clinic_service ORDER BY service_name");
    }

    public static void insertService(String name, BigDecimal charge) throws SQLException {
        Database.update("INSERT INTO clinic_service (service_name, standard_charge) VALUES (?, ?)", name, charge);
    }

    public static void updateService(int id, String name, BigDecimal charge) throws SQLException {
        Database.update("UPDATE clinic_service SET service_name = ?, standard_charge = ? WHERE service_id = ?",
                name, charge, id);
    }
}
