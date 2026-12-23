package bms.ui;

import bms.core.BankService;
import bms.core.ValidationException;
import bms.db.Database;
import java.awt.Component;
import java.awt.Image;
import java.net.URL;
import java.sql.SQLException;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;

/** Shared helpers for the Swing screens: the service instance, icons and error dialogs. */
final class Ui {

    private static BankService service;

    private Ui() {
    }

    static synchronized BankService service() {
        if (service == null) {
            service = new BankService(Database.fromEnvironment());
        }
        return service;
    }

    /** Loads an image from {@code src/main/resources/icons}, so it works from any working directory. */
    static ImageIcon icon(String name, int width, int height) {
        URL url = Ui.class.getResource("/icons/" + name);
        if (url == null) {
            return new ImageIcon();
        }
        Image scaled = new ImageIcon(url).getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    /** The ATM background used by the transaction screens. */
    static JLabel atmBackground() {
        JLabel bg = new JLabel(icon("atm.jpg", 1000, 1180));
        bg.setBounds(0, 0, 960, 1080);
        return bg;
    }

    static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message);
    }

    /** Shows a friendly message for validation problems and a generic one for database errors. */
    static void error(Component parent, Exception e) {
        if (e instanceof ValidationException) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Check your input", JOptionPane.WARNING_MESSAGE);
        } else if (e instanceof SQLException) {
            System.err.println("Database error: " + e);
            JOptionPane.showMessageDialog(parent,
                    "Could not reach the database. Check DB_URL, DB_USER and DB_PASSWORD.\n" + e.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        } else {
            e.printStackTrace();
            JOptionPane.showMessageDialog(parent, "Unexpected error: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
