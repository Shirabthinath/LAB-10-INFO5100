package proof.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;

/** A combo box with the same rounded white box as the text fields and a small chevron. */
final class RoundedComboUI extends BasicComboBoxUI {

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        JComboBox<?> box = (JComboBox<?>) c;
        box.setOpaque(false);
        box.setBorder(new EmptyBorder(3, 9, 3, 3));
        box.setFont(Theme.body(15));
        box.setForeground(Theme.TEXT);
        box.setBackground(Theme.SURFACE);
        box.setFocusable(true);
        if (listBox != null) {
            listBox.setBackground(Theme.SURFACE);
            listBox.setForeground(Theme.TEXT);
            listBox.setSelectionBackground(Theme.ACCENT_SOFT);
            listBox.setSelectionForeground(Theme.TEXT);
        }
        if (popup instanceof JComponent) {
            ((JComponent) popup).setBorder(new LineBorder(Theme.LINE, 1));
        }
        box.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                box.repaint();
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                box.repaint();
            }
        });
    }

    @Override
    protected JButton createArrowButton() {
        JButton b = new JButton() {
            @Override
            public void paint(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.MUTED);
                g2.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(30, 30);
            }
        };
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusable(false);
        b.setBorder(new EmptyBorder(0, 0, 0, 0));
        return b;
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
        // the rounded box is drawn in update(), so nothing to paint here
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        Dimension d = super.getPreferredSize(c);
        return new Dimension(d.width, Math.max(d.height, 42));
    }

    @Override
    public void update(Graphics g, JComponent c) {
        RoundedFieldUI.paintBox(g, c);
        paint(g, c);
    }
}
