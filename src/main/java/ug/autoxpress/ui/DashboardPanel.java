package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import ug.autoxpress.dao.ReportDao;

/** First screen after login: today's key figures and what needs attention. */
public class DashboardPanel extends JPanel implements Refreshable {

    private final JLabel salesToday = new JLabel();
    private final JLabel cashToday = new JLabel();
    private final JLabel profitMonth = new JLabel();
    private final JLabel owed = new JLabel();
    private final JLabel overdue = new JLabel();
    private final JLabel jobsOpen = new JLabel();
    private final JLabel reorder = new JLabel();
    private final JLabel stockUnits = new JLabel();
    private final JTable lowStock = Ui.table();

    public DashboardPanel() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new BorderLayout());
        top.add(Ui.title("Dashboard - " + LocalDate.now()), BorderLayout.WEST);
        top.add(Ui.button("Refresh", this::refresh), BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(2, 4, 8, 8));
        cards.add(card("Sales today (UGX)", salesToday));
        cards.add(card("Cash collected today (UGX)", cashToday));
        cards.add(card("Profit this month (UGX)", profitMonth));
        cards.add(card("Units in stock", stockUnits));
        cards.add(card("Owed by customers (UGX)", owed));
        cards.add(card("Overdue (UGX)", overdue));
        cards.add(card("Clinic jobs not finished", jobsOpen));
        cards.add(card("Products to re-order", reorder));

        JPanel centre = new JPanel(new BorderLayout(8, 8));
        centre.add(cards, BorderLayout.NORTH);
        centre.add(Ui.titled(new JScrollPane(lowStock), "Products at or below re-order level"), BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);
    }

    private JPanel card(String caption, JLabel value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Ui.LIGHT);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Ui.GREEN), BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        p.add(new JLabel(caption), BorderLayout.NORTH);
        value.setFont(value.getFont().deriveFont(Font.BOLD, 22f));
        value.setForeground(Ui.GREEN);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    @Override
    public void refresh() {
        try {
            salesToday.setText(Ui.format(ReportDao.salesToday()));
            cashToday.setText(Ui.format(ReportDao.cashToday()));
            profitMonth.setText(Ui.format(ReportDao.profitThisMonth()));
            owed.setText(Ui.format(ReportDao.totalOwed()));
            overdue.setText(Ui.format(ReportDao.overdue()));
            stockUnits.setText(String.format("%,d",
                    ReportDao.count("SELECT COALESCE(SUM(quantity_in_stock), 0) FROM batch_item")));
            jobsOpen.setText(String.valueOf(ReportDao.count(
                    "SELECT COUNT(*) FROM clinic_job WHERE status IN ('RECEIVED','IN_PROGRESS')")));
            reorder.setText(String.valueOf(ReportDao.count(
                    "SELECT COUNT(*) FROM v_stock WHERE stock_status = 'REORDER'")));
            lowStock.setModel(ReportDao.run("Re-order list (low stock)", LocalDate.now(), LocalDate.now()));
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
