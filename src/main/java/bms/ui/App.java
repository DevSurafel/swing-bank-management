package bms.ui;

import javax.swing.SwingUtilities;

/** Entry point: opens the login screen on the Swing event thread. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Login::new);
    }
}
