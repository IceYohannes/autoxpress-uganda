package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import ug.autoxpress.dao.AuthDao;
import ug.autoxpress.dao.ClinicDao;

/** ADMIN only: user accounts (employees) and the tire clinic price list. */
public class AdminPanel extends JPanel implements Refreshable {

    // employees
    private final JTable employees = Ui.table();
    private final JTextField name = new JTextField(16);
    private final JTextField phone = new JTextField();
    private final JComboBox<String> role = new JComboBox<>(new String[] {"SALES", "STORE", "CLINIC", "ADMIN"});
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();

    // clinic price list
    private final JTable services = Ui.table();
    private final JTextField serviceName = new JTextField(16);
    private final JTextField serviceCharge = new JTextField();

    public AdminPanel() {
        super(new GridLayout(1, 2, 8, 8));

        // ---- employees ----
        JPanel emp = new JPanel(new BorderLayout());
        emp.add(new JScrollPane(employees), BorderLayout.CENTER);
        employees.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && Ui.cell(employees, "ID") != null) {
                name.setText(Ui.text(Ui.cell(employees, "Name")));
                phone.setText(Ui.text(Ui.cell(employees, "Phone")));
                role.setSelectedItem(Ui.cell(employees, "Role"));
                username.setText(Ui.text(Ui.cell(employees, "Username")));
                password.setText("");
            }
        });
        JPanel empForm = new JPanel(new BorderLayout());
        empForm.add(Ui.form("Full name:", name, "Phone:", phone, "Role:", role,
                "Username:", username, "Password (new users):", password), BorderLayout.CENTER);
        JPanel eb = new JPanel(new FlowLayout(FlowLayout.LEFT));
        eb.add(Ui.button("Add user", this::addEmployee));
        eb.add(Ui.button("Update", this::updateEmployee));
        eb.add(Ui.button("Reset password", this::resetPassword));
        eb.add(Ui.button("Activate / Deactivate", this::toggleActive));
        empForm.add(eb, BorderLayout.SOUTH);
        emp.add(empForm, BorderLayout.SOUTH);
        add(Ui.titled(emp, "Employees / user accounts"));

        // ---- clinic services ----
        JPanel svc = new JPanel(new BorderLayout());
        svc.add(new JScrollPane(services), BorderLayout.CENTER);
        services.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && Ui.cell(services, "ID") != null) {
                serviceName.setText(Ui.text(Ui.cell(services, "Service")));
                serviceCharge.setText(((java.math.BigDecimal) Ui.cell(services, "Charge")).toPlainString());
            }
        });
        JPanel svcForm = new JPanel(new BorderLayout());
        svcForm.add(Ui.form("Service:", serviceName, "Standard charge (UGX):", serviceCharge), BorderLayout.CENTER);
        JPanel sb = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sb.add(Ui.button("Add service", this::addService));
        sb.add(Ui.button("Update selected", this::updateService));
        svcForm.add(sb, BorderLayout.SOUTH);
        svc.add(svcForm, BorderLayout.SOUTH);
        add(Ui.titled(svc, "Tire clinic price list"));
    }

    @Override
    public void refresh() {
        try {
            employees.setModel(AuthDao.list());
            services.setModel(ClinicDao.services());
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private Integer selectedEmployee() {
        Object id = Ui.cell(employees, "ID");
        if (id == null) {
            throw new IllegalArgumentException("Select an employee first.");
        }
        return ((Number) id).intValue();
    }

    private void addEmployee() {
        try {
            String pw = new String(password.getPassword());
            if (pw.length() < 6) {
                throw new IllegalArgumentException("Password must have at least 6 characters.");
            }
            AuthDao.insert(Ui.required("Full name", name.getText()), Ui.optional(phone.getText()),
                    (String) role.getSelectedItem(), Ui.required("Username", username.getText()).toLowerCase(), pw);
            password.setText("");
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void updateEmployee() {
        try {
            AuthDao.update(selectedEmployee(), Ui.required("Full name", name.getText()), Ui.optional(phone.getText()),
                    (String) role.getSelectedItem());
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void resetPassword() {
        try {
            int id = selectedEmployee();
            String pw = JOptionPane.showInputDialog(this, "New password (at least 6 characters):");
            if (pw == null) {
                return;
            }
            if (pw.length() < 6) {
                throw new IllegalArgumentException("Password must have at least 6 characters.");
            }
            AuthDao.resetPassword(id, Ui.text(Ui.cell(employees, "Username")), pw);
            Ui.info(this, "Password changed.");
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void toggleActive() {
        try {
            int id = selectedEmployee();
            boolean active = "Yes".equals(Ui.cell(employees, "Active"));
            AuthDao.setActive(id, !active);
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void addService() {
        try {
            ClinicDao.insertService(Ui.required("Service", serviceName.getText()),
                    Ui.money("Charge", serviceCharge.getText()));
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void updateService() {
        try {
            Object id = Ui.cell(services, "ID");
            if (id == null) {
                throw new IllegalArgumentException("Select a service first.");
            }
            ClinicDao.updateService(((Number) id).intValue(), Ui.required("Service", serviceName.getText()),
                    Ui.money("Charge", serviceCharge.getText()));
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
