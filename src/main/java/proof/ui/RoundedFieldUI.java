package proof.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.JTextComponent;

/** Rounded white text boxes with an orange outline while you type in them. */
final class RoundedFieldUI {

    private RoundedFieldUI() {
    }

    static void install(JTextField f) {
        f.setOpaque(false);
        f.setUI(f instanceof JPasswordField ? new PasswordUI() : new TextUI());
        f.setBorder(new EmptyBorder(10, 13, 10, 13));
        f.setFont(Theme.body(15));
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.TEXT);
        f.setSelectionColor(Theme.ACCENT_SOFT);
        f.setSelectedTextColor(Theme.TEXT);
        f.setDisabledTextColor(Theme.MUTED);
        if (f.getClientProperty("proof.focus") == null) {
            f.putClientProperty("proof.focus", Boolean.TRUE);
            f.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    f.repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    f.repaint();
                }
            });
        }
    }

    /** Draws the rounded box. Shared by the text field, password field and combo box. */
    static void paintBox(Graphics g, JComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = c.getWidth();
        int h = c.getHeight();
        boolean editable = c.isEnabled() && !(c instanceof JTextComponent && !((JTextComponent) c).isEditable());
        g2.setColor(editable ? Theme.SURFACE : Theme.SURFACE_2);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 20, 20));
        if (c.hasFocus()) {
            g2.setColor(Theme.ACCENT);
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 18, 18));
        } else {
            g2.setColor(Theme.LINE);
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 20, 20));
        }
        g2.dispose();
    }

    private static final class TextUI extends BasicTextFieldUI {
        @Override
        public void update(Graphics g, JComponent c) {
            paintBox(g, c);
            paint(g, c);
        }
    }

    private static final class PasswordUI extends BasicPasswordFieldUI {
        @Override
        public void update(Graphics g, JComponent c) {
            paintBox(g, c);
            paint(g, c);
        }
    }
}
