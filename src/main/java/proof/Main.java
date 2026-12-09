package proof;

import javax.swing.SwingUtilities;
import proof.ui.LoginFrame;
import proof.ui.Theme;

/** Starts the Proof app. Docker must be running (docker compose up -d) before logging in. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new LoginFrame().setVisible(true);
        });
    }
}
