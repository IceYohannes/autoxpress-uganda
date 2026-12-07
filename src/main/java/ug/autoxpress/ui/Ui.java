package ug.autoxpress.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableModel;
import ug.autoxpress.model.Item;

/**
 * Small helper methods used by all screens, so the screens stay short:
 * messages, number/date checking, building forms, tables and CSV export.
 */
public final class Ui {

    public static final Color GREEN = new Color(0, 102, 51);
    public static final Color LIGHT = new Color(236, 244, 238);
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0");

    private Ui() { }

    // ------------------------------------------------------------ messages

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "AutoXpress", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Shows an error in words a shop worker understands. */
    public static void error(Component parent, Exception e) {
        String msg = e.getMessage();
        if (e instanceof SQLException sql) {
            if (sql.getErrorCode() == 1451) {
                msg = "This record is used elsewhere (e.g. in sales or batches) and cannot be deleted.";
            } else if (sql.getErrorCode() == 1062) {
                msg = "That value already exists. Codes, numbers and usernames must be unique.\n" + msg;
            } else if (sql.getErrorCode() == 0 && msg != null && msg.contains("Communications link failure")) {
                msg = "Cannot reach the database. Is MySQL (XAMPP) running?";
            }
        }
        JOptionPane.showMessageDialog(parent, msg, "Problem", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, "Please confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // ------------------------------------------------------------ reading input
    // Each method throws IllegalArgumentException with a clear message if the input is wrong.

    public static String required(String field, String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return text.trim();
    }

    /** Empty text becomes NULL in the database. */
    public static String optional(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    public static BigDecimal money(String field, String text) {
        try {
            BigDecimal v = new BigDecimal(required(field, text).replace(",", ""));
            if (v.signum() < 0) {
                throw new IllegalArgumentException(field + " cannot be negative.");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a number, e.g. 150000");
        }
    }

    public static int positiveInt(String field, String text) {
        try {
            int v = Integer.parseInt(required(field, text).replace(",", ""));
            if (v <= 0) {
                throw new IllegalArgumentException(field + " must be more than 0.");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a whole number.");
        }
    }

    public static LocalDate date(String field, String text) {
        try {
            return LocalDate.parse(required(field, text));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(field + " must be a date written as YYYY-MM-DD, e.g. 2026-12-31");
        }
    }

    public static String format(BigDecimal v) {
        return v == null ? "0" : MONEY.format(v);
    }

    // ------------------------------------------------------------ building screens

    /**
     * Builds a two-column form: label on the left, field on the right.
     * Call it as form("Name:", nameField, "Phone:", phoneField, ...).
     */
    public static JPanel form(Object... labelsAndFields) {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < labelsAndFields.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            p.add(new JLabel(labelsAndFields[i].toString()), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            p.add((Component) labelsAndFields[i + 1], c);
        }
        return p;
    }

    public static JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 18f));
        l.setForeground(GREEN);
        l.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        return l;
    }

    public static <T extends JComponent> T titled(T comp, String title) {
        comp.setBorder(BorderFactory.createTitledBorder(title));
        return comp;
    }

    /** A read-only table: click a column header to sort; numbers shown as 1,250,000. */
    public static JTable table() {
        JTable t = new JTable();
        t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(22);
        t.setFillsViewportHeight(true);
        DefaultTableCellRenderer numbers = new DefaultTableCellRenderer() {
            @Override protected void setValue(Object v) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                setText(v instanceof BigDecimal b ? format(b) : v == null ? "" : v.toString());
            }
        };
        t.setDefaultRenderer(BigDecimal.class, numbers);
        t.setDefaultRenderer(Number.class, numbers);
        t.setDefaultRenderer(Integer.class, numbers);
        t.setDefaultRenderer(Long.class, numbers);
        return t;
    }

    /** Value of a column (by its heading) in the selected row, or null if nothing is selected. */
    public static Object cell(JTable t, String column) {
        int row = t.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int modelRow = t.convertRowIndexToModel(row);   // the table may be sorted
        TableModel m = t.getModel();
        for (int c = 0; c < m.getColumnCount(); c++) {
            if (m.getColumnName(c).equals(column)) {
                return m.getValueAt(modelRow, c);
            }
        }
        throw new IllegalArgumentException("No column " + column);
    }

    public static String text(Object v) {
        return v == null ? "" : v.toString();
    }

    public static void fill(JComboBox<Item> box, List<Item> items) {
        box.removeAllItems();
        items.forEach(box::addItem);
    }

    /** Selects the drop-down entry with this database id. */
    public static void select(JComboBox<Item> box, int id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).id() == id) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    // ------------------------------------------------------------ export

    /** Saves what a table shows into a CSV file that Excel can open. */
    public static void exportCsv(Component parent, JTable t, String suggestedName) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(suggestedName.replaceAll("[^A-Za-z0-9]+", "_") + ".csv"));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try (PrintWriter out = new PrintWriter(fc.getSelectedFile(), StandardCharsets.UTF_8)) {
            TableModel m = t.getModel();
            for (int c = 0; c < m.getColumnCount(); c++) {
                out.print((c > 0 ? "," : "") + csv(m.getColumnName(c)));
            }
            out.println();
            for (int r = 0; r < t.getRowCount(); r++) {
                int mr = t.convertRowIndexToModel(r);
                for (int c = 0; c < m.getColumnCount(); c++) {
                    out.print((c > 0 ? "," : "") + csv(text(m.getValueAt(mr, c))));
                }
                out.println();
            }
            info(parent, "Saved to " + fc.getSelectedFile());
        } catch (IOException e) {
            error(parent, e);
        }
    }

    private static String csv(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
