package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import ug.autoxpress.dao.CustomerDao;

/**
 * CUSTOMERS: the standard "CRUD" screen pattern used across this program.
 *   C = Create (Add new)   R = Read (the table)   U = Update   D = Delete
 * Click a row -> its values are copied into the form -> edit -> Update.
 */
public class CustomersPanel extends JPanel implements Refreshable {

    private final JTextField search = new JTextField(18);
    private final JTable table = Ui.table();

    private Integer selectedId;   // null = nothing selected (adding a new customer)
    private final JComboBox<String> type = new JComboBox<>(new String[] {"INDIVIDUAL", "ORGANIZATION"});
    private final JTextField name = new JTextField(20);
    private final JTextField contact = new JTextField();
    private final JTextField phone = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField address = new JTextField();
    private final JTextField tin = new JTextField();
    private final JTextField creditLimit = new JTextField("0");

    public CustomersPanel() {
        super(new BorderLayout());

        JPanel left = new JPanel(new BorderLayout());
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchRow.add(new JLabel("Search name / phone / TIN:"));
        searchRow.add(search);
        searchRow.add(Ui.button("Search", this::refresh));
        search.addActionListener(e -> refresh());       // Enter key searches too
        left.add(searchRow, BorderLayout.NORTH);
        left.add(new JScrollPane(table), BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelected();
            }
        });

        JPanel right = new JPanel(new BorderLayout());
        right.add(Ui.title("Customer details"), BorderLayout.NORTH);
        right.add(Ui.form(
                "Type:", type,
                "Name / company:", name,
                "Contact person:", contact,
                "Phone:", phone,
                "Email:", email,
                "Address:", address,
                "TIN (URA):", tin,
                "Credit limit (UGX):", creditLimit), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(Ui.button("Clear / New", this::clearForm));
        buttons.add(Ui.button("Add new", this::add));
        buttons.add(Ui.button("Update", this::update));
        buttons.add(Ui.button("Delete", this::delete));
        right.add(buttons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.68);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            table.setModel(CustomerDao.list(search.getText().trim()));
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void loadSelected() {
        Object id = Ui.cell(table, "ID");
        if (id == null) {
            return;
        }
        selectedId = ((Number) id).intValue();
        type.setSelectedItem(Ui.text(Ui.cell(table, "Type")));
        name.setText(Ui.text(Ui.cell(table, "Name")));
        contact.setText(Ui.text(Ui.cell(table, "Contact person")));
        phone.setText(Ui.text(Ui.cell(table, "Phone")));
        email.setText(Ui.text(Ui.cell(table, "Email")));
        address.setText(Ui.text(Ui.cell(table, "Address")));
        tin.setText(Ui.text(Ui.cell(table, "TIN")));
        creditLimit.setText(((BigDecimal) Ui.cell(table, "Credit limit")).toPlainString());
    }

    private void clearForm() {
        selectedId = null;
        table.clearSelection();
        type.setSelectedIndex(0);
        for (JTextField f : new JTextField[] {name, contact, phone, email, address, tin}) {
            f.setText("");
        }
        creditLimit.setText("0");
    }

    private void checkOrganisation() {
        if ("ORGANIZATION".equals(type.getSelectedItem()) && contact.getText().isBlank()) {
            throw new IllegalArgumentException("An organisation needs a contact person.");
        }
    }

    private void add() {
        try {
            checkOrganisation();
            CustomerDao.insert((String) type.getSelectedItem(), Ui.required("Name", name.getText()),
                    Ui.optional(contact.getText()), Ui.optional(phone.getText()), Ui.optional(email.getText()),
                    Ui.optional(address.getText()), Ui.optional(tin.getText()),
                    Ui.money("Credit limit", creditLimit.getText()));
            Ui.info(this, "Customer added.");
            clearForm();
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void update() {
        try {
            if (selectedId == null) {
                throw new IllegalArgumentException("Select a customer in the table first.");
            }
            checkOrganisation();
            CustomerDao.update(selectedId, (String) type.getSelectedItem(), Ui.required("Name", name.getText()),
                    Ui.optional(contact.getText()), Ui.optional(phone.getText()), Ui.optional(email.getText()),
                    Ui.optional(address.getText()), Ui.optional(tin.getText()),
                    Ui.money("Credit limit", creditLimit.getText()));
            Ui.info(this, "Customer updated.");
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void delete() {
        try {
            if (selectedId == null) {
                throw new IllegalArgumentException("Select a customer in the table first.");
            }
            if (Ui.confirm(this, "Delete " + name.getText() + "?")) {
                CustomerDao.delete(selectedId);
                clearForm();
                refresh();
            }
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
