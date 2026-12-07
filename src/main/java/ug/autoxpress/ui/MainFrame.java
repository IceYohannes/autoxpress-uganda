package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JTabbedPane;
import ug.autoxpress.model.Employee;
import ug.autoxpress.model.Session;

/**
 * The main window: one TAB per part of the business.
 * Which tabs you see depends on your ROLE (ADMIN sees everything).
 */
public class MainFrame extends JFrame {

    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame() {
        Employee me = Session.user();
        setTitle("AutoXpress Uganda Ltd - Tires & Spare Parts System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));

        // role-based access: who can open what
        addTab("Dashboard", new DashboardPanel());
        if (me.is("ADMIN", "SALES")) {
            addTab("Sales", new SalesPanel());
        }
        if (me.is("ADMIN", "SALES", "CLINIC")) {
            addTab("Customers", new CustomersPanel());
            addTab("Payments & Debtors", new PaymentsPanel());
        }
        if (me.is("ADMIN", "CLINIC")) {
            addTab("Tire Clinic", new ClinicPanel());
        }
        if (me.is("ADMIN", "STORE", "SALES")) {
            addTab("Products & Stock", new ProductsPanel());
        }
        if (me.is("ADMIN", "STORE")) {
            addTab("Imports (4quire book)", new BatchesPanel());
            addTab("Suppliers", new SuppliersPanel());
        }
        addTab("Reports", new ReportsPanel());
        if (me.is("ADMIN")) {
            addTab("Admin", new AdminPanel());
        }

        // when a tab is opened, reload its data so it is always up to date
        tabs.addChangeListener(e -> {
            Component c = tabs.getSelectedComponent();
            if (c instanceof Refreshable r) {
                r.refresh();
            }
        });

        JMenuBar menu = new JMenuBar();
        JMenu file = new JMenu("File");
        JMenuItem logout = new JMenuItem("Log out");
        logout.addActionListener(e -> {
            Session.logout();
            dispose();
            LoginDialog.showLogin();
        });
        JMenuItem exit = new JMenuItem("Exit");
        exit.addActionListener(e -> System.exit(0));
        file.add(logout);
        file.add(exit);
        menu.add(file);
        setJMenuBar(menu);

        JLabel status = new JLabel("Logged in as " + me.fullName() + "  (" + me.role() + ")");
        status.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        add(tabs, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);
        ((Refreshable) tabs.getComponentAt(0)).refresh();
    }

    private void addTab(String title, Component panel) {
        tabs.addTab(title, panel);
    }
}
