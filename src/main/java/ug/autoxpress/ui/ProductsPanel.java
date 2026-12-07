package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import ug.autoxpress.dao.ProductDao;
import ug.autoxpress.model.Item;

/**
 * PRODUCTS & STOCK: the catalogue of tires and spare parts, with current stock from the v_stock view.
 * Stock itself is NOT typed here: it goes up when a batch is received (Imports tab)
 * and down when a sale is saved (Sales tab).
 */
public class ProductsPanel extends JPanel implements Refreshable {

    private final JTextField search = new JTextField(18);
    private final JTable table = Ui.table();

    private Integer selectedId;
    private final JTextField code = new JTextField(14);
    private final JTextField name = new JTextField();
    private final JComboBox<Item> category = new JComboBox<>();
    private final JTextField brand = new JTextField();
    private final JComboBox<String> condition = new JComboBox<>(new String[] {"NEW", "USED"});
    private final JTextField tireSize = new JTextField();
    private final JTextField partNo = new JTextField();
    private final JTextField fits = new JTextField();
    private final JTextField reorder = new JTextField("5");

    public ProductsPanel() {
        super(new BorderLayout());

        JPanel left = new JPanel(new BorderLayout());
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchRow.add(new JLabel("Search code / name / brand / size / vehicle:"));
        searchRow.add(search);
        searchRow.add(Ui.button("Search", this::refresh));
        searchRow.add(Ui.button("Export CSV", () -> Ui.exportCsv(this, table, "stock")));
        search.addActionListener(e -> refresh());
        left.add(searchRow, BorderLayout.NORTH);
        left.add(new JScrollPane(table), BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelected();
            }
        });

        JPanel right = new JPanel(new BorderLayout());
        right.add(Ui.title("Product details"), BorderLayout.NORTH);
        right.add(Ui.form(
                "Product code:", code,
                "Name:", name,
                "Category:", category,
                "Brand:", brand,
                "Condition:", condition,
                "Tire size (tires):", tireSize,
                "Part number (parts):", partNo,
                "Fits vehicles:", fits,
                "Re-order level:", reorder), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(Ui.button("New category...", this::addCategory));
        buttons.add(Ui.button("Clear / New", this::clearForm));
        buttons.add(Ui.button("Add new", this::add));
        buttons.add(Ui.button("Update", this::update));
        buttons.add(Ui.button("Delete", this::delete));
        right.add(buttons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.7);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            table.setModel(ProductDao.list(search.getText().trim()));
            Ui.fill(category, ProductDao.categories());
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void loadSelected() {
        Object id = Ui.cell(table, "ID");
        if (id == null) {
            return;
        }
        try {
            selectedId = ((Number) id).intValue();
            code.setText(Ui.text(Ui.cell(table, "Code")));
            name.setText(Ui.text(Ui.cell(table, "Product")));
            Ui.select(category, ProductDao.categoryOf(selectedId));
            brand.setText(Ui.text(Ui.cell(table, "Brand")));
            condition.setSelectedItem(Ui.text(Ui.cell(table, "Condition")));
            tireSize.setText(Ui.text(Ui.cell(table, "Tire size")));
            partNo.setText(Ui.text(Ui.cell(table, "Part no")));
            fits.setText(Ui.text(Ui.cell(table, "Fits")));
            reorder.setText(Ui.text(Ui.cell(table, "Reorder at")));
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void clearForm() {
        selectedId = null;
        table.clearSelection();
        for (JTextField f : new JTextField[] {code, name, brand, tireSize, partNo, fits}) {
            f.setText("");
        }
        reorder.setText("5");
    }

    private int categoryId() {
        Item c = (Item) category.getSelectedItem();
        if (c == null) {
            throw new IllegalArgumentException("Choose a category.");
        }
        // a tire must have a size; a spare part should not
        boolean isTire = c.label().endsWith("[TIRE]");
        if (isTire && tireSize.getText().isBlank()) {
            throw new IllegalArgumentException("Tires need a tire size, e.g. 195/65R15");
        }
        if (!isTire && !tireSize.getText().isBlank()) {
            throw new IllegalArgumentException("Only tires have a tire size. Leave it empty for spare parts.");
        }
        return c.id();
    }

    private int reorderLevel() {
        try {
            int v = Integer.parseInt(reorder.getText().trim());
            if (v < 0) {
                throw new NumberFormatException();
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Re-order level must be 0 or more.");
        }
    }

    private void add() {
        try {
            ProductDao.insert(Ui.required("Code", code.getText()).toUpperCase(), Ui.required("Name", name.getText()),
                    categoryId(), Ui.optional(brand.getText()), (String) condition.getSelectedItem(),
                    Ui.optional(tireSize.getText()), Ui.optional(partNo.getText()), Ui.optional(fits.getText()),
                    reorderLevel());
            clearForm();
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void update() {
        try {
            if (selectedId == null) {
                throw new IllegalArgumentException("Select a product first.");
            }
            ProductDao.update(selectedId, Ui.required("Code", code.getText()).toUpperCase(),
                    Ui.required("Name", name.getText()), categoryId(), Ui.optional(brand.getText()),
                    (String) condition.getSelectedItem(), Ui.optional(tireSize.getText()),
                    Ui.optional(partNo.getText()), Ui.optional(fits.getText()), reorderLevel());
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void delete() {
        try {
            if (selectedId == null) {
                throw new IllegalArgumentException("Select a product first.");
            }
            if (Ui.confirm(this, "Delete product " + code.getText() + "?")) {
                ProductDao.delete(selectedId);
                clearForm();
                refresh();
            }
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void addCategory() {
        try {
            String cname = JOptionPane.showInputDialog(this, "New category name (e.g. Batteries):");
            if (cname == null) {
                return;
            }
            Object kind = JOptionPane.showInputDialog(this, "Is it a tire or a spare part category?", "Kind",
                    JOptionPane.QUESTION_MESSAGE, null, new String[] {"TIRE", "SPARE_PART"}, "SPARE_PART");
            if (kind == null) {
                return;
            }
            ProductDao.addCategory(Ui.required("Category name", cname), kind.toString());
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
