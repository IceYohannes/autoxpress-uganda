package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.dao.CustomerDao;
import ug.autoxpress.dao.SaleDao;
import ug.autoxpress.model.Choice;
import ug.autoxpress.model.Item;
import ug.autoxpress.model.Line;
import ug.autoxpress.model.Session;

/**
 * The digital SALES BOOK.
 * Left: make a new sale (pick customer, add items to the cart, choose cash or credit, save).
 * Right: list of past sales; double-click one to see its receipt.
 */
public class SalesPanel extends JPanel implements Refreshable {

    // --- new sale ---
    private final JComboBox<Item> customer = new JComboBox<>();
    private final JComboBox<String> terms = new JComboBox<>(new String[] {"CASH", "CREDIT"});
    private final JTextField dueDate = new JTextField();
    private final JComboBox<Choice> stock = new JComboBox<>();
    private final JTextField qty = new JTextField("1");
    private final JTextField price = new JTextField();
    private final List<Line> cart = new ArrayList<>();
    private final DefaultTableModel cartModel =
            new DefaultTableModel(new Object[] {"Item", "Qty", "Unit price", "Amount"}, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
    private final JTable cartTable = new JTable(cartModel);
    private final JLabel total = new JLabel("TOTAL: 0");
    private final JTextField paidNow = new JTextField("0");
    private final JComboBox<String> method =
            new JComboBox<>(new String[] {"CASH", "MOBILE_MONEY", "BANK", "CHEQUE"});
    private final JTextField reference = new JTextField();
    private final JTextField notes = new JTextField();

    // --- history ---
    private final JTextField from = new JTextField(LocalDate.now().minusDays(30).toString(), 9);
    private final JTextField to = new JTextField(LocalDate.now().toString(), 9);
    private final JTable history = Ui.table();
    private final JTable historyLines = Ui.table();

    public SalesPanel() {
        super(new BorderLayout());
        dueDate.setEnabled(false);
        terms.addActionListener(e -> {
            boolean credit = "CREDIT".equals(terms.getSelectedItem());
            dueDate.setEnabled(credit);
            if (credit && dueDate.getText().isBlank()) {
                dueDate.setText(LocalDate.now().plusDays(30).toString());   // default: 30 days
            }
        });
        stock.addActionListener(e -> {
            Choice c = (Choice) stock.getSelectedItem();
            if (c != null) {
                price.setText(c.price().toPlainString());   // suggest the resale price from the 4quire book
            }
        });

        JPanel newSale = new JPanel(new BorderLayout(4, 4));
        newSale.add(Ui.title("New sale"), BorderLayout.NORTH);

        JPanel addLine = Ui.form(
                "Customer:", customer,
                "Payment terms:", terms,
                "Due date (credit):", dueDate,
                "Item in stock:", stock,
                "Quantity:", qty,
                "Unit price (UGX):", price);
        JPanel lineButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        lineButtons.add(Ui.button("Add to cart", this::addToCart));
        lineButtons.add(Ui.button("Remove selected", this::removeFromCart));
        JPanel top = new JPanel(new BorderLayout());
        top.add(addLine, BorderLayout.CENTER);
        top.add(lineButtons, BorderLayout.SOUTH);

        total.setFont(total.getFont().deriveFont(Font.BOLD, 16f));
        JPanel pay = Ui.form(
                "Amount paid now:", paidNow,
                "Paid by:", method,
                "Reference (MoMo/cheque):", reference,
                "Notes:", notes);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(total, BorderLayout.NORTH);
        bottom.add(pay, BorderLayout.CENTER);
        JPanel saveRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        saveRow.add(Ui.button("Clear", this::clearSale));
        saveRow.add(Ui.button("SAVE SALE", this::saveSale));
        bottom.add(saveRow, BorderLayout.SOUTH);

        newSale.add(top, BorderLayout.NORTH);
        JPanel middle = new JPanel(new BorderLayout());
        middle.add(Ui.titled(new JScrollPane(cartTable), "Cart"), BorderLayout.CENTER);
        middle.add(bottom, BorderLayout.SOUTH);
        newSale.add(middle, BorderLayout.CENTER);
        newSale.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        // history side
        JPanel hist = new JPanel(new BorderLayout(4, 4));
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filter.add(new JLabel("From"));
        filter.add(from);
        filter.add(new JLabel("To"));
        filter.add(to);
        filter.add(Ui.button("Show", this::loadHistory));
        filter.add(Ui.button("Receipt", this::showReceipt));
        hist.add(filter, BorderLayout.NORTH);
        history.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadLines();
            }
        });
        JSplitPane histSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                Ui.titled(new JScrollPane(history), "Sales book"),
                Ui.titled(new JScrollPane(historyLines), "Items in selected sale"));
        histSplit.setResizeWeight(0.65);
        hist.add(histSplit, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, newSale, hist);
        split.setResizeWeight(0.45);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            Object keepCustomer = customer.getSelectedItem();
            Ui.fill(customer, CustomerDao.items());
            if (keepCustomer instanceof Item i) {
                Ui.select(customer, i.id());
            }
            stock.removeAllItems();
            SaleDao.stockChoices().forEach(stock::addItem);
            loadHistory();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void addToCart() {
        try {
            Choice c = (Choice) stock.getSelectedItem();
            if (c == null) {
                throw new IllegalArgumentException("Choose an item.");
            }
            int q = Ui.positiveInt("Quantity", qty.getText());
            BigDecimal p = Ui.money("Unit price", price.getText());
            int alreadyInCart = cart.stream().filter(l -> l.id() == c.id()).mapToInt(Line::quantity).sum();
            if (q + alreadyInCart > c.available()) {
                throw new IllegalArgumentException("Only " + c.available() + " in stock in this batch.");
            }
            cart.removeIf(l -> l.id() == c.id());     // one line per batch item: merge quantities
            cart.add(new Line(c.id(), c.label(), q + alreadyInCart, p, null));
            showCart();
            qty.setText("1");
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void removeFromCart() {
        int row = cartTable.getSelectedRow();
        if (row >= 0) {
            cart.remove(row);
            showCart();
        }
    }

    private BigDecimal cartTotal() {
        return cart.stream().map(Line::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void showCart() {
        cartModel.setRowCount(0);
        for (Line l : cart) {
            cartModel.addRow(new Object[] {l.label(), l.quantity(), Ui.format(l.price()), Ui.format(l.total())});
        }
        total.setText("TOTAL: UGX " + Ui.format(cartTotal()));
        if ("CASH".equals(terms.getSelectedItem())) {
            paidNow.setText(cartTotal().toPlainString());   // cash sale: pays everything now
        }
    }

    private void saveSale() {
        try {
            Item cust = (Item) customer.getSelectedItem();
            if (cust == null) {
                throw new IllegalArgumentException("Choose a customer.");
            }
            if (cart.isEmpty()) {
                throw new IllegalArgumentException("The cart is empty.");
            }
            String t = (String) terms.getSelectedItem();
            BigDecimal saleTotal = cartTotal();
            BigDecimal paid = Ui.money("Amount paid now", paidNow.getText());
            LocalDate due = null;

            // ---- business rules ----
            if (paid.compareTo(saleTotal) > 0) {
                throw new IllegalArgumentException("Amount paid is more than the total.");
            }
            if ("CASH".equals(t) && paid.compareTo(saleTotal) != 0) {
                throw new IllegalArgumentException("A cash sale must be paid in full. Use CREDIT for deferred payment.");
            }
            if ("CREDIT".equals(t)) {
                if (cust.id() == 1) {
                    throw new IllegalArgumentException("Walk-in customers cannot buy on credit. Register the customer first.");
                }
                due = Ui.date("Due date", dueDate.getText());
                if (due.isBefore(LocalDate.now())) {
                    throw new IllegalArgumentException("Due date cannot be in the past.");
                }
                BigDecimal newBalance = CustomerDao.balance(cust.id()).add(saleTotal).subtract(paid);
                BigDecimal limit = CustomerDao.creditLimit(cust.id());
                if (newBalance.compareTo(limit) > 0 && !Ui.confirm(this,
                        "This customer would owe UGX " + Ui.format(newBalance) + " but the credit limit is UGX "
                      + Ui.format(limit) + ".\nAllow it anyway?")) {
                    return;
                }
            }

            int saleId = SaleDao.save(cust.id(), Session.user().id(), t, due, Ui.optional(notes.getText()),
                    cart, paid, (String) method.getSelectedItem(), Ui.optional(reference.getText()));
            clearSale();
            refresh();
            receiptDialog(saleId);
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void clearSale() {
        cart.clear();
        showCart();
        paidNow.setText("0");
        reference.setText("");
        notes.setText("");
        terms.setSelectedItem("CASH");
        dueDate.setText("");
    }

    private void loadHistory() {
        try {
            history.setModel(SaleDao.history(Ui.date("From", from.getText()), Ui.date("To", to.getText())));
            historyLines.setModel(new DefaultTableModel());
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void loadLines() {
        Object id = Ui.cell(history, "Receipt no");
        if (id != null) {
            try {
                historyLines.setModel(SaleDao.lines(((Number) id).intValue()));
            } catch (Exception e) {
                Ui.error(this, e);
            }
        }
    }

    private void showReceipt() {
        Object id = Ui.cell(history, "Receipt no");
        if (id == null) {
            Ui.info(this, "Select a sale first.");
            return;
        }
        receiptDialog(((Number) id).intValue());
    }

    /** Shows the receipt with a Print button (uses the computer's printer). */
    private void receiptDialog(int saleId) {
        try {
            JTextArea text = new JTextArea(SaleDao.receipt(saleId), 24, 44);
            text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            text.setEditable(false);
            Object[] options = {"Print", "Close"};
            int choice = JOptionPane.showOptionDialog(this, new JScrollPane(text), "Receipt",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[1]);
            if (choice == 0) {
                text.print();
            }
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
