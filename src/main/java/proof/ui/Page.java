package proof.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import proof.dao.DataAccessException;
import proof.service.BusinessRuleException;

/**
 * Base class of every screen in the main window: a big title, a grey subtitle, a message banner
 * for results and problems, and the screen's own content below.
 *
 * Subclasses build their content, call {@link #setContent}, and implement {@link #reload()},
 * which reads the data again. The main window calls {@link #refresh()} each time the screen is shown.
 * Actions run through {@link #attempt}, so a rule that is broken or a database that is down shows a
 * friendly message in the banner instead of a stack trace.
 */
abstract class Page extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int BANNER_WIDTH = 980;

    private final JLabel lblBanner = new JLabel();
    private final JPanel head = new JPanel(new BorderLayout(0, 6));

    Page(String title, String subtitle) {
        setLayout(new BorderLayout(0, 18));
        setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        Theme.heading(lblTitle, 30);
        JLabel lblSub = new JLabel(subtitle);
        Theme.muted(lblSub);
        head.setOpaque(false);
        head.add(lblTitle, BorderLayout.NORTH);
        head.add(lblSub, BorderLayout.CENTER);
        Theme.alert(lblBanner);
        lblBanner.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        JPanel bannerHolder = new JPanel(new BorderLayout());
        bannerHolder.setOpaque(false);
        bannerHolder.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        bannerHolder.add(lblBanner, BorderLayout.CENTER);
        head.add(bannerHolder, BorderLayout.SOUTH);
        add(head, BorderLayout.NORTH);
    }

    /** Sets what is shown under the header. */
    protected void setContent(JComponent content) {
        add(content, BorderLayout.CENTER);
    }

    /** Reads the data again and fills the tables. Called by {@link #refresh()}. */
    protected abstract void reload();

    /** Called by the main window each time this screen is opened: clears the old message and reloads. */
    final void shown() {
        clearBanner();
        refresh();
    }

    /** Reloads, showing a message instead of crashing when something goes wrong. */
    final void refresh() {
        attempt(this::reload);
    }

    /** Runs an action. Returns true when it worked; otherwise the reason is shown in the banner. */
    protected final boolean attempt(Runnable action) {
        try {
            action.run();
            return true;
        } catch (BusinessRuleException e) {
            problem(e.getMessage());
        } catch (DataAccessException e) {
            problem(e.isConstraintViolation()
                    ? "The database refused that change. Please check the values and try again."
                    : "Cannot reach the database. Is Docker running?");
        }
        return false;
    }

    protected final void success(String message) {
        Theme.showAlert(lblBanner, message, Theme.Kind.OK, BANNER_WIDTH);
        revalidateAll();
    }

    protected final void problem(String message) {
        Theme.showAlert(lblBanner, message, Theme.Kind.ERR, BANNER_WIDTH);
        revalidateAll();
    }

    protected final void clearBanner() {
        Theme.showAlert(lblBanner, "", Theme.Kind.OK, BANNER_WIDTH);
        revalidateAll();
    }

    private void revalidateAll() {
        head.revalidate();
        revalidate();
        repaint();
    }

    /** The window this screen is in, used as the owner of dialogs. */
    protected final java.awt.Window window() {
        Component c = this;
        while (c != null && !(c instanceof java.awt.Window)) {
            c = c.getParent();
        }
        return (java.awt.Window) c;
    }
}
