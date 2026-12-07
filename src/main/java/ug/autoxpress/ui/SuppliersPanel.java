package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import ug.autoxpress.dao.SupplierDao;

/** SUPPLIERS in Italy, Germany, Japan, Kenya, China... Same CRUD pattern as CustomersPanel. */
public class SuppliersPanel extends JPanel implements Refreshable {

    private final JTable table = Ui.table();
    private Integer selectedId;
    private final JTextField name = new JTextField(20);
    private final JComboBox<String> country = new JComboBox<>();
    private final JTextField phone = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField address = new JTextField();

    public SuppliersPanel() {
        super(new BorderLayout());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelected();
            }
        });

        JPanel right = new JPanel(new BorderLayout());
        right.add(Ui.title("Supplier details"), BorderLayout.NORTH);
        right.add(Ui.form("Supplier name:", name, "Country:", country, "Phone:", phone,
                "Email:", email, "Address:", address), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(Ui.button("New country...", this::addCountry));
        buttons.add(Ui.button("Clear / New", this::clearForm));
        buttons.add(Ui.button("Add new", this::add));
        buttons.add(Ui.button("Update", this::update));
        buttons.add(Ui.button("Delete", this::delete));
        right.add(buttons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(table), right);
        split.setResizeWeight(0.65);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            table.setModel(SupplierDao.list());
            country.removeAllItems();
            SupplierDao.countries().forEach(country::addItem);
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    /** "JP - Japan" -> "JP" */
    private String countryCode() {
        Object c = country.getSelectedItem();
        if (c == null) {
            throw new IllegalArgumentException("Choose a country.");
        }
        return c.toString().substring(0, 2);
    }

    private void loadSelected() {
        Object id = Ui.cell(table, "ID");
        if (id == null) {
            return;
        }
        selectedId = ((Number) id).intValue();
        name.setText(Ui.text(Ui.cell(table, "Supplier")));
        String countryName = Ui.text(Ui.cell(table, "Country"));
        for (int i = 0; i < country.getItemCount(); i++) {
            if (country.getItemAt(i).endsWith(countryName)) {
                country.setSelectedIndex(i);
            }
        }
        phone.setText(Ui.text(Ui.cell(table, "Phone")));
        email.setText(Ui.text(Ui.cell(table, "Email")));
        address.setText(Ui.text(Ui.cell(table, "Address")));
    }

    private void clearForm() {
        selectedId = null;
        table.clearSelection();
        name.setText("");
        phone.setText("");
        email.setText("");
        address.setText("");
    }

    private void add() {
        try {
            SupplierDao.insert(Ui.required("Supplier name", name.getText()), countryCode(),
                    Ui.optional(phone.getText()), Ui.optional(email.getText()), Ui.optional(address.getText()));
            clearForm();
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void update() {
        try {
            if (selectedId == null) {
                throw new IllegalArgumentException("Select a supplier first.");
            }
            SupplierDao.update(selectedId, Ui.required("Supplier name", name.getText()), countryCode(),
                    Ui.optional(phone.getText()), Ui.optional(email.getText()), Ui.optional(address.getText()));
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void delete() {
        try {
            if (selectedId == null) {
                throw new IllegalArgumentException("Select a supplier first.");
            }
            if (Ui.confirm(this, "Delete supplier " + name.getText() + "?")) {
                SupplierDao.delete(selectedId);
                clearForm();
                refresh();
            }
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void addCountry() {
        try {
            String code = JOptionPane.showInputDialog(this, "2-letter country code (e.g. AE):");
            if (code == null) {
                return;
            }
            String cname = JOptionPane.showInputDialog(this, "Country name (e.g. United Arab Emirates):");
            if (cname == null) {
                return;
            }
            code = Ui.required("Code", code).toUpperCase();
            if (code.length() != 2) {
                throw new IllegalArgumentException("The code must be exactly 2 letters.");
            }
            SupplierDao.addCountry(code, Ui.required("Country name", cname));
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
