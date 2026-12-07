package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.time.LocalDate;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import ug.autoxpress.dao.ReportDao;

/** REPORTS: choose a report and a date range, then Run, Print or Export to CSV (Excel). */
public class ReportsPanel extends JPanel implements Refreshable {

    private static final String DAILY = "Daily summary (uses 'From' date)";

    private final JComboBox<String> report = new JComboBox<>();
    private final JTextField from = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 9);
    private final JTextField to = new JTextField(LocalDate.now().toString(), 9);
    private final JTable table = Ui.table();

    public ReportsPanel() {
        super(new BorderLayout());
        ReportDao.REPORTS.keySet().forEach(report::addItem);
        report.addItem(DAILY);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(new JLabel("Report:"));
        bar.add(report);
        bar.add(new JLabel("From"));
        bar.add(from);
        bar.add(new JLabel("To"));
        bar.add(to);
        bar.add(Ui.button("Run", this::run));
        bar.add(Ui.button("Print", this::print));
        bar.add(Ui.button("Export CSV", () -> Ui.exportCsv(this, table, (String) report.getSelectedItem())));
        report.addActionListener(e -> run());

        add(bar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        run();
    }

    private void run() {
        try {
            String name = (String) report.getSelectedItem();
            LocalDate f = Ui.date("From", from.getText());
            LocalDate t = Ui.date("To", to.getText());
            if (t.isBefore(f)) {
                throw new IllegalArgumentException("'To' date is before 'From' date.");
            }
            table.setModel(DAILY.equals(name) ? ReportDao.daily(f) : ReportDao.run(name, f, t));
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void print() {
        try {
            table.print(JTable.PrintMode.FIT_WIDTH,
                    new MessageFormat("AutoXpress Uganda - " + report.getSelectedItem()),
                    new MessageFormat(from.getText() + " to " + to.getText() + "   page {0}"));
        } catch (PrinterException e) {
            Ui.error(this, e);
        }
    }
}
