package proof.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Small message and yes/no dialogs in the Proof style (used instead of the grey default pop-ups). */
final class Dialogs {

    private Dialogs() {
    }

    /** Asks the person to confirm. Returns true only when they press the confirm button. */
    static boolean confirm(Window owner, String title, String message, String confirmText, boolean dangerous) {
        boolean[] answer = {false};
        JDialog dialog = new JDialog(owner, "Proof - " + title, JDialog.ModalityType.APPLICATION_MODAL);
        Theme.install();
        dialog.setIconImage(Theme.appIcon());
        dialog.setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(26, 30, 22, 30));
        dialog.setContentPane(root);

        JLabel lblTitle = new JLabel(title);
        Theme.heading(lblTitle, 24);
        root.add(lblTitle, BorderLayout.NORTH);
        JLabel lblMessage = new JLabel();
        Theme.wrap(lblMessage, message, 380);
        root.add(lblMessage, BorderLayout.CENTER);

        JButton btnYes = new JButton(confirmText);
        JButton btnNo = new JButton("Cancel");
        if (dangerous) {
            Theme.danger(btnYes);
        } else {
            Theme.primary(btnYes);
        }
        Theme.secondary(btnNo);
        btnYes.addActionListener(e -> {
            answer[0] = true;
            dialog.dispose();
        });
        btnNo.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(btnNo);
        buttons.add(btnYes);
        root.add(buttons, BorderLayout.SOUTH);

        Theme.apply(dialog.getRootPane());
        dialog.getRootPane().setDefaultButton(btnNo);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return answer[0];
    }

    /** A message with one OK button. */
    static void info(Window owner, String title, String message) {
        JDialog dialog = new JDialog(owner, "Proof - " + title, JDialog.ModalityType.APPLICATION_MODAL);
        Theme.install();
        dialog.setIconImage(Theme.appIcon());
        dialog.setResizable(false);
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(26, 30, 22, 30));
        dialog.setContentPane(root);
        JLabel lblTitle = new JLabel(title);
        Theme.heading(lblTitle, 24);
        root.add(lblTitle, BorderLayout.NORTH);
        JLabel lblMessage = new JLabel();
        Theme.wrap(lblMessage, message, 380);
        root.add(lblMessage, BorderLayout.CENTER);
        JButton btnOk = new JButton("OK");
        btnOk.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(btnOk);
        root.add(buttons, BorderLayout.SOUTH);
        Theme.apply(dialog.getRootPane());
        dialog.getRootPane().setDefaultButton(btnOk);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
