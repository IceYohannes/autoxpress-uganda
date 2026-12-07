package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.dao.BatchDao;
import ug.autoxpress.dao.ProductDao;
import ug.autoxpress.dao.SupplierDao;
import ug.autoxpress.model.Item;
import ug.autoxpress.model.Line;
import ug.autoxpress.model.Session;

/**
 * IMPORTS: the digital '4quire' book.
 * Left: receive a new batch (header + lines with unit cost and resale price).
 * Right: all batches received; click one to see its lines and what is still in stock.
 */
public class BatchesPanel extends JPanel implements Refreshable {

    private final JTextField batchNo = new JTextField(14);
    private final JComboBox<Item> supplier = new JComboBox<>();
    private final JTextField received = new JTextField(LocalDate.now().toString());
    private final JTextField invoice = new JTextField();
    private final JTextField shipping = new JTextField("0");
    private final JTextField notes = new JTextField();

    private final JComboBox<Item> product = new JComboBox<>();
    private final JTextField qty = new JTextField();
    private final JTextField unitCost = new JTextField();
    private final JTextField resale = new JTextField();
    private final List<Line> lines = new ArrayList<>();
    private final DefaultTableModel linesModel = new DefaultTableModel(
            new Object[] {"Product", "Qty", "Unit cost", "Resale price", "Line cost"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable linesTable = new JTable(linesModel);

    private final JTable batches = Ui.table();
    private final JTable batchLines = Ui.table();

    public BatchesPanel() {
        super(new BorderLayout());

        JPanel entry = new JPanel(new BorderLayout(4, 4));
        entry.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JPanel header = Ui.titled(Ui.form(
                "Batch number:", batchNo,
                "Supplier:", supplier,
                "Date received:", received,
                "Supplier invoice:", invoice,
                "Shipping + clearing (UGX):", shipping,
                "Notes:", notes), "1. Batch details");
        JPanel lineForm = Ui.titled(Ui.form(
                "Product:", product,
                "Quantity:", qty,
                "Unit cost (UGX):", unitCost,
                "Resale price (UGX):", resale), "2. Add each item in the batch");
        JPanel lineButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        lineButtons.add(Ui.button("Add line", this::addLine));
        lineButtons.add(Ui.button("Remove selected line", this::removeLine));
        JPanel lineBox = new JPanel(new BorderLayout());
        lineBox.add(lineForm, BorderLayout.CENTER);
        lineBox.add(lineButtons, BorderLayout.SOUTH);

        JPanel forms = new JPanel(new BorderLayout());
        forms.add(header, BorderLayout.NORTH);
        forms.add(lineBox, BorderLayout.CENTER);
        entry.add(forms, BorderLayout.NORTH);
        entry.add(Ui.titled(new JScrollPane(linesTable), "Lines in this batch"), BorderLayout.CENTER);
        JPanel save = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        save.add(Ui.button("Clear", this::clearAll));
        save.add(Ui.button("3. SAVE BATCH", this::saveBatch));
        entry.add(save, BorderLayout.SOUTH);

        JPanel listSide = new JPanel(new BorderLayout());
        JPanel listButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        listButtons.add(Ui.button("Refresh", this::refresh));
        listButtons.add(Ui.button("Delete selected batch", this::deleteBatch));
        listSide.add(listButtons, BorderLayout.NORTH);
        batches.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadBatchLines();
            }
        });
        JSplitPane listSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                Ui.titled(new JScrollPane(batches), "Batches received"),
                Ui.titled(new JScrollPane(batchLines), "Lines of selected batch"));
        listSplit.setResizeWeight(0.5);
        listSide.add(listSplit, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, entry, listSide);
        split.setResizeWeight(0.4);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            Ui.fill(supplier, SupplierDao.items());
            Ui.fill(product, ProductDao.items());
            batches.setModel(BatchDao.list());
            batchLines.setModel(new DefaultTableModel());
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void addLine() {
        try {
            Item p = (Item) product.getSelectedItem();
            if (p == null) {
                throw new IllegalArgumentException("Choose a product.");
            }
            if (lines.stream().anyMatch(l -> l.id() == p.id())) {
                throw new IllegalArgumentException("This product is already in the batch. Remove it first to change it.");
            }
            int q = Ui.positiveInt("Quantity", qty.getText());
            BigDecimal cost = Ui.money("Unit cost", unitCost.getText());
            BigDecimal price = Ui.money("Resale price", resale.getText());
            if (price.compareTo(cost) < 0 && !Ui.confirm(this, "Resale price is LOWER than cost. Continue?")) {
                return;
            }
            lines.add(new Line(p.id(), p.label(), q, cost, price));
            linesModel.addRow(new Object[] {p.label(), q, Ui.format(cost), Ui.format(price),
                Ui.format(cost.multiply(BigDecimal.valueOf(q)))});
            qty.setText("");
            unitCost.setText("");
            resale.setText("");
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void removeLine() {
        int row = linesTable.getSelectedRow();
        if (row >= 0) {
            lines.remove(row);
            linesModel.removeRow(row);
        }
    }

    private void saveBatch() {
        try {
            Item s = (Item) supplier.getSelectedItem();
            if (s == null) {
                throw new IllegalArgumentException("Choose a supplier.");
            }
            if (lines.isEmpty()) {
                throw new IllegalArgumentException("Add at least one line to the batch.");
            }
            LocalDate date = Ui.date("Date received", received.getText());
            if (date.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("Date received cannot be in the future.");
            }
            int id = BatchDao.save(Ui.required("Batch number", batchNo.getText()).toUpperCase(), s.id(), date,
                    Ui.optional(invoice.getText()), Ui.money("Shipping", shipping.getText()),
                    Ui.optional(notes.getText()), Session.user().id(), lines);
            Ui.info(this, "Batch saved (id " + id + "). Stock has been increased.");
            clearAll();
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void clearAll() {
        lines.clear();
        linesModel.setRowCount(0);
        batchNo.setText("");
        invoice.setText("");
        shipping.setText("0");
        notes.setText("");
        received.setText(LocalDate.now().toString());
    }

    private void loadBatchLines() {
        Object id = Ui.cell(batches, "ID");
        if (id != null) {
            try {
                batchLines.setModel(BatchDao.lines(((Number) id).intValue()));
            } catch (Exception e) {
                Ui.error(this, e);
            }
        }
    }

    private void deleteBatch() {
        Object id = Ui.cell(batches, "ID");
        if (id == null) {
            Ui.info(this, "Select a batch first.");
            return;
        }
        try {
            if (Ui.confirm(this, "Delete batch " + Ui.cell(batches, "Batch no") + " and all its lines?")) {
                BatchDao.delete(((Number) id).intValue());
                refresh();
            }
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
