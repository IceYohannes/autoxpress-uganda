package ug.autoxpress;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import ug.autoxpress.ui.LoginDialog;

/**
 * START HERE. This is the program's entry point (the main method).
 *
 * Flow:  main()  ->  LoginDialog  ->  (if the password is right)  MainFrame with tabs.
 */
public final class App {

    private App() { }

    public static void main(String[] args) {
        // Swing screens must be created on the "Event Dispatch Thread"; invokeLater does that.
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); // nicer built-in look
            } catch (Exception ignored) {
                // keep the default look if Nimbus is not available
            }
            LoginDialog.showLogin();
        });
    }
}
