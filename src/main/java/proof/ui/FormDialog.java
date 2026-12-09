package proof.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import proof.dao.DataAccessException;
import proof.service.BusinessRuleException;

/**
 * A modal dialog in the Proof style: title, short explanation, the form, an error banner and two buttons.
 * Subclasses build their fields, then call {@link #build} once.
 */
abstract class FormDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JLabel lblError = new JLabel();
    private final String title;
    private final String subtitle;
    private final int formWidth;
    private JComponent form;

    FormDialog(Window owner, String title, String subtitle, int formWidth) {
        super(owner, "Proof - " + title, ModalityType.APPLICATION_MODAL);
        Theme.install();
        this.title = title;
        this.subtitle = subtitle;
        this.formWidth = formWidth;
        setIconImage(Theme.appIcon());
        setResizable(false);
    }

    /** Assembles the dialog around {@code form}. Call this last in the subclass constructor. */
    protected final void build(JComponent form, JButton primary, JButton cancel) {
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBorder(BorderFactory.createEmptyBorder(26, 30, 24, 30));
        setContentPane(root);

        JPanel head = new JPanel(new BorderLayout(0, 6));
        head.setOpaque(false);
        JLabel lblTitle = new JLabel(title);
        Theme.heading(lblTitle, 28);
        head.add(lblTitle, BorderLayout.NORTH);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel lblSub = new JLabel();
            Theme.muted(lblSub);
            Theme.wrap(lblSub, subtitle, formWidth);
            head.add(lblSub, BorderLayout.CENTER);
        }
        root.add(head, BorderLayout.NORTH);

        root.add(form, BorderLayout.CENTER);
        this.form = form;

        Theme.alert(lblError);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        Theme.secondary(cancel);
        buttons.add(cancel);
        buttons.add(primary);
        JPanel south = new JPanel(new BorderLayout(0, 12));
        south.setOpaque(false);
        south.add(lblError, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);

        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(primary);
        Theme.apply(getRootPane());
        repack();
        setLocationRelativeTo(getOwner());
    }

    /**
     * Sizes the dialog to its content again. The form is held at the dialog's width but is free to be as tall as its
     * fields need, which changes when a note wraps to another line or an error appears.
     */
    protected final void repack() {
        form.setPreferredSize(null);
        form.setPreferredSize(new Dimension(formWidth, form.getPreferredSize().height));
        pack();
    }

    /** Shows a problem inside the dialog, so the dialog stays open and the person can fix it. */
    protected final void showError(String message) {
        Theme.showAlert(lblError, message, Theme.Kind.ERR, formWidth - 30);
        repack();
    }

    /** Runs an action; the dialog closes only if it worked. Problems are shown in the dialog. */
    protected final boolean attempt(Runnable action) {
        try {
            action.run();
            return true;
        } catch (BusinessRuleException e) {
            showError(e.getMessage());
        } catch (DataAccessException e) {
            showError("Cannot reach the database. Is Docker running?");
        }
        return false;
    }
}
