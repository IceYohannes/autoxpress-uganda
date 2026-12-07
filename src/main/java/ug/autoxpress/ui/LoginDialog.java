package ug.autoxpress.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import ug.autoxpress.dao.AuthDao;
import ug.autoxpress.model.Employee;
import ug.autoxpress.model.Session;

/** The login window. Only active employees with the right password get in. */
public class LoginDialog extends JDialog {

    private final JTextField username = new JTextField(16);
    private final JPasswordField password = new JPasswordField(16);

    public LoginDialog() {
        setTitle("AutoXpress Uganda - Login");
        setModal(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        content.add(Ui.title("AutoXpress Uganda Ltd"), BorderLayout.NORTH);
        content.add(Ui.form("Username:", username, "Password:", password), BorderLayout.CENTER);

        JButton login = Ui.button("Login", this::doLogin);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(Ui.button("Exit", () -> System.exit(0)));
        buttons.add(login);
        content.add(buttons, BorderLayout.SOUTH);

        setContentPane(content);
        getRootPane().setDefaultButton(login);   // pressing Enter = clicking Login
        pack();
        setLocationRelativeTo(null);             // centre on screen
    }

    private void doLogin() {
        try {
            Employee e = AuthDao.login(username.getText().trim(), new String(password.getPassword()));
            if (e == null) {
                Ui.info(this, "Wrong username or password.");
                password.setText("");
                return;
            }
            Session.login(e);
            dispose();                            // close the login window
            new MainFrame().setVisible(true);     // open the main window
        } catch (Exception ex) {
            Ui.error(this, ex);
        }
    }

    public static void showLogin() {
        new LoginDialog().setVisible(true);
    }
}
