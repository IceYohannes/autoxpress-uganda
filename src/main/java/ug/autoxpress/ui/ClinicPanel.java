package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import ug.autoxpress.dao.ClinicDao;
import ug.autoxpress.dao.CustomerDao;
import ug.autoxpress.model.Choice;
import ug.autoxpress.model.Item;
import ug.autoxpress.model.Line;

/**
 * TIRE CLINIC book.
 * Left: book in a vehicle/tire (customer, reg no, problem, services to do).
 * Right: all jobs; move a job along RECEIVED -> IN_PROGRESS -> COMPLETED -> COLLECTED.
 * Payment for jobs is received in the "Payments & Debtors" tab.
 */
public class ClinicPanel extends JPanel implements Refreshable {

    private static final String[] STATUSES = {"RECEIVED", "IN_PROGRESS", "COMPLETED", "COLLECTED", "CANCELLED"};

    private final JComboBox<Item> customer = new JComboBox<>();
    private final JTextField reg = new JTextField(12);
    private final JTextField make = new JTextField();
    private final JTextField tire = new JTextField();
    private final JTextField problem = new JTextField();
    private final JComboBox<Item> technician = new JComboBox<>();
    private final JComboBox<String> terms = new JComboBox<>(new String[] {"CASH", "CREDIT"});

    private final JComboBox<Choice> service = new JComboBox<>();
    private final JTextField qty = new JTextField("1");
    private final JTextField charge = new JTextField();
    private final List<Line> services = new ArrayList<>();
    private final DefaultTableModel servicesModel =
            new DefaultTableModel(new Object[] {"Service", "Qty", "Charge", "Amount"}, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
    private final JTable servicesTable = new JTable(servicesModel);
    private final JLabel total = new JLabel("Total: 0");

    private final JComboBox<String> filter = new JComboBox<>(
            new String[] {"ALL", "RECEIVED", "IN_PROGRESS", "COMPLETED", "COLLECTED", "CANCELLED"});
    private final JComboBox<String> newStatus = new JComboBox<>(STATUSES);
    private final JTable jobs = Ui.table();
    private final JTable jobServices = Ui.table();

    public ClinicPanel() {
        super(new BorderLayout());
        service.addActionListener(e -> {
            Choice c = (Choice) service.getSelectedItem();
            if (c != null) {
                charge.setText(c.price().toPlainString());   // standard charge from the price list
            }
        });

        JPanel entry = new JPanel(new BorderLayout(4, 4));
        entry.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JPanel jobForm = Ui.titled(Ui.form(
                "Customer:", customer,
                "Vehicle reg no:", reg,
                "Vehicle make/model:", make,
                "Tire details:", tire,
                "Problem:", problem,
                "Technician:", technician,
                "Payment terms:", terms), "1. Job card");
        JPanel serviceForm = Ui.titled(Ui.form("Service:", service, "Quantity:", qty, "Charge (UGX):", charge),
                "2. Services to do");
        JPanel serviceButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        serviceButtons.add(Ui.button("Add service", this::addService));
        serviceButtons.add(Ui.button("Remove selected", this::removeService));
        serviceButtons.add(total);
        JPanel sBox = new JPanel(new BorderLayout());
        sBox.add(serviceForm, BorderLayout.CENTER);
        sBox.add(serviceButtons, BorderLayout.SOUTH);
        JPanel forms = new JPanel(new BorderLayout());
        forms.add(jobForm, BorderLayout.NORTH);
        forms.add(sBox, BorderLayout.CENTER);
        entry.add(forms, BorderLayout.NORTH);
        entry.add(new JScrollPane(servicesTable), BorderLayout.CENTER);
        JPanel save = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        save.add(Ui.button("Clear", this::clearAll));
        save.add(Ui.button("3. SAVE JOB", this::saveJob));
        entry.add(save, BorderLayout.SOUTH);

        JPanel listSide = new JPanel(new BorderLayout());
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(new JLabel("Show:"));
        bar.add(filter);
        filter.addActionListener(e -> loadJobs());
        bar.add(new JLabel("   Set selected job to:"));
        bar.add(newStatus);
        bar.add(Ui.button("Update status", this::updateStatus));
        bar.add(Ui.button("Add service to selected job", this::addServiceToJob));
        listSide.add(bar, BorderLayout.NORTH);
        jobs.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadJobServices();
            }
        });
        JSplitPane listSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                Ui.titled(new JScrollPane(jobs), "Clinic jobs"),
                Ui.titled(new JScrollPane(jobServices), "Services on selected job"));
        listSplit.setResizeWeight(0.65);
        listSide.add(listSplit, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, entry, listSide);
        split.setResizeWeight(0.38);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            Ui.fill(customer, CustomerDao.items());
            Ui.fill(technician, ClinicDao.technicians());
            service.removeAllItems();
            ClinicDao.serviceChoices().forEach(service::addItem);
            loadJobs();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void loadJobs() {
        try {
            jobs.setModel(ClinicDao.jobs((String) filter.getSelectedItem()));
            jobServices.setModel(new DefaultTableModel());
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void loadJobServices() {
        Object id = Ui.cell(jobs, "Job no");
        if (id != null) {
            try {
                jobServices.setModel(ClinicDao.jobServices(((Number) id).intValue()));
                newStatus.setSelectedItem(Ui.cell(jobs, "Status"));
            } catch (Exception e) {
                Ui.error(this, e);
            }
        }
    }

    private void addService() {
        try {
            Choice c = (Choice) service.getSelectedItem();
            if (c == null) {
                throw new IllegalArgumentException("Choose a service.");
            }
            if (services.stream().anyMatch(l -> l.id() == c.id())) {
                throw new IllegalArgumentException("Already added. Remove it to change the quantity.");
            }
            Line l = new Line(c.id(), c.label(), Ui.positiveInt("Quantity", qty.getText()),
                    Ui.money("Charge", charge.getText()), null);
            services.add(l);
            servicesModel.addRow(new Object[] {l.label(), l.quantity(), Ui.format(l.price()), Ui.format(l.total())});
            showTotal();
            qty.setText("1");
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void removeService() {
        int row = servicesTable.getSelectedRow();
        if (row >= 0) {
            services.remove(row);
            servicesModel.removeRow(row);
            showTotal();
        }
    }

    private void showTotal() {
        BigDecimal t = services.stream().map(Line::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        total.setText("   Total: UGX " + Ui.format(t));
    }

    private void saveJob() {
        try {
            Item c = (Item) customer.getSelectedItem();
            if (c == null) {
                throw new IllegalArgumentException("Choose a customer.");
            }
            if ("CREDIT".equals(terms.getSelectedItem()) && c.id() == 1) {
                throw new IllegalArgumentException("Walk-in customers must pay cash.");
            }
            Item t = (Item) technician.getSelectedItem();
            int id = ClinicDao.save(c.id(), Ui.required("Vehicle reg no", reg.getText()).toUpperCase(),
                    Ui.optional(make.getText()), Ui.optional(tire.getText()), Ui.optional(problem.getText()),
                    t == null ? null : t.id(), (String) terms.getSelectedItem(), services);
            Ui.info(this, "Job card no " + id + " saved.");
            clearAll();
            loadJobs();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private void clearAll() {
        services.clear();
        servicesModel.setRowCount(0);
        showTotal();
        for (JTextField f : new JTextField[] {reg, make, tire, problem}) {
            f.setText("");
        }
    }

    private Integer selectedJob() {
        Object id = Ui.cell(jobs, "Job no");
        if (id == null) {
            Ui.info(this, "Select a job in the list first.");
            return null;
        }
        return ((Number) id).intValue();
    }

    private void updateStatus() {
        Integer id = selectedJob();
        if (id == null) {
            return;
        }
        try {
            ClinicDao.setStatus(id, (String) newStatus.getSelectedItem());
            loadJobs();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    /** Uses the service/quantity/charge typed in section 2 and adds it to the selected job. */
    private void addServiceToJob() {
        Integer id = selectedJob();
        if (id == null) {
            return;
        }
        try {
            Choice c = (Choice) service.getSelectedItem();
            if (c == null) {
                throw new IllegalArgumentException("Choose a service in section 2.");
            }
            ClinicDao.addService(id, c.id(), Ui.positiveInt("Quantity", qty.getText()),
                    Ui.money("Charge", charge.getText()));
            loadJobs();
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }
}
