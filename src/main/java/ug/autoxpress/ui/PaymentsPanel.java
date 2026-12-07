package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.dao.PaymentDao;
import ug.autoxpress.model.Session;

/**
 * PAYMENTS & DEBTORS (deferred payment).
 * 1. Pick a debtor (top).  2. Pick one of their unpaid sales/jobs.  3. Enter the amount received.
 */
public class PaymentsPanel extends JPanel implements Refreshable {

    private final JTable debtors = Ui.table();
    private final JTable unpaid = Ui.table();
    private final JTable paymentHistory = Ui.table();
    private final JTextField amount = new JTextField(12);
    private final JComboBox<String> method = new JComboBox<>(new String[] {"CASH", "MOBILE_MONEY", "BANK", "CHEQUE"});
    private final JTextField reference = new JTextField(12);

    public PaymentsPanel() {
        super(new BorderLayout());
        debtors.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadCustomer();
            }
        });
        unpaid.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && Ui.cell(unpaid, "Balance") != null) {
                amount.setText(((BigDecimal) Ui.cell(unpaid, "Balance")).toPlainString()); // suggest full balance
            }
        });

        JPanel payForm = new JPanel(new FlowLayout(FlowLayout.LEFT));
        payForm.add(Ui.form("Amount (UGX):", amount, "Method:", method, "Reference:", reference));
        payForm.add(Ui.button("RECORD PAYMENT", this::record));

        JPanel bottom = new JPanel(new BorderLayout());
        JSplitPane lists = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                Ui.titled(new JScrollPane(unpaid), "2. Unpaid sales (SALE) and clinic jobs (JOB)"),
                Ui.titled(new JScrollPane(paymentHistory), "Payments already received"));
        lists.setResizeWeight(0.5);
        bottom.add(lists, BorderLayout.CENTER);
        bottom.add(Ui.titled(payForm, "3. Receive payment"), BorderLayout.SOUTH);

        JPanel top = new JPanel(new BorderLayout());
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.add(Ui.button("Refresh", this::refresh));
        topBar.add(Ui.button("Export debtors CSV", () -> Ui.exportCsv(this, debtors, "debtors")));
        top.add(topBar, BorderLayout.NORTH);
        top.add(Ui.titled(new JScrollPane(debtors), "1. Debtors - customers who owe money"), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, bottom);
        split.setResizeWeight(0.45);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            debtors.setModel(PaymentDao.debtors());
            unpaid.setModel(new DefaultTableModel());
            paymentHistory.setModel(new DefaultTableModel());
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void loadCustomer() {
        Object id = Ui.cell(debtors, "ID");
        if (id == null) {
            return;
        }
        try {
            int customerId = ((Number) id).intValue();
            unpaid.setModel(PaymentDao.unpaid(customerId));
            paymentHistory.setModel(PaymentDao.history(customerId));
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void record() {
        try {
            Object kind = Ui.cell(unpaid, "Kind");
            if (kind == null) {
                throw new IllegalArgumentException("Select the unpaid sale or job being paid.");
            }
            int number = ((Number) Ui.cell(unpaid, "No")).intValue();
            BigDecimal balance = (BigDecimal) Ui.cell(unpaid, "Balance");
            BigDecimal amt = Ui.money("Amount", amount.getText());
            if (amt.signum() == 0) {
                throw new IllegalArgumentException("Amount must be more than 0.");
            }
            if (amt.compareTo(balance) > 0) {
                throw new IllegalArgumentException("Amount is more than the balance of UGX " + Ui.format(balance));
            }
            if (!"CASH".equals(method.getSelectedItem()) && reference.getText().isBlank()) {
                throw new IllegalArgumentException("Enter the mobile money / bank / cheque reference.");
            }
            PaymentDao.record(kind.toString(), number, amt, (String) method.getSelectedItem(),
                    Ui.optional(reference.getText()), Session.user().id());
            Ui.info(this, "Payment of UGX " + Ui.format(amt) + " recorded.");
            amount.setText("");
            reference.setText("");
            refresh();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
