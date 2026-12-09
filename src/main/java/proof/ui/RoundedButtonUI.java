package proof.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.JComponent;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** Paints a button the way the web prototype does: rounded, flat, orange when primary. */
final class RoundedButtonUI extends BasicButtonUI {

    enum Style {
        PRIMARY(12, new Insets(11, 20, 11, 20), true),
        SECONDARY(12, new Insets(10, 18, 10, 18), true),
        DANGER(12, new Insets(10, 18, 10, 18), true),
        LINK(4, new Insets(2, 2, 2, 2), true),
        NAV(10, new Insets(8, 12, 8, 12), false),
        NAV_ACTIVE(10, new Insets(8, 12, 8, 12), true);

        final int radius;
        final Insets padding;
        final boolean bold;

        Style(int radius, Insets padding, boolean bold) {
            this.radius = radius;
            this.padding = padding;
            this.bold = bold;
        }
    }

    private final Style style;

    RoundedButtonUI(Style style) {
        this.style = style;
    }

    @Override
    protected void installDefaults(AbstractButton b) {
        super.installDefaults(b);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setBorder(new EmptyBorder(style.padding));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(style.bold ? Theme.bodyBold(15) : Theme.body(15));
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        AbstractButton b = (AbstractButton) c;
        ButtonModel m = b.getModel();
        boolean hover = b.isEnabled() && m.isRollover();
        boolean pressed = b.isEnabled() && m.isArmed() && m.isPressed();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (!b.isEnabled()) {
            g2.setComposite(AlphaComposite.SrcOver.derive(0.5f));
        }
        int w = c.getWidth();
        int h = c.getHeight();
        RoundRectangle2D fill = new RoundRectangle2D.Float(0, 0, w, h, style.radius * 2f, style.radius * 2f);
        RoundRectangle2D edge = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, style.radius * 2f, style.radius * 2f);
        switch (style) {
            case PRIMARY:
                g2.setColor(pressed ? darker(Theme.ACCENT) : hover ? lighter(Theme.ACCENT) : Theme.ACCENT);
                g2.fill(fill);
                break;
            case SECONDARY:
                if (hover || pressed) {
                    g2.setColor(Theme.SURFACE_2);
                    g2.fill(fill);
                }
                g2.setColor(Theme.LINE);
                g2.draw(edge);
                break;
            case DANGER:
                if (hover || pressed) {
                    g2.setColor(Theme.ERR_BG);
                    g2.fill(fill);
                }
                g2.setColor(new Color(Theme.ERR.getRed(), Theme.ERR.getGreen(), Theme.ERR.getBlue(), 140));
                g2.draw(edge);
                break;
            case NAV:
                if (hover) {
                    g2.setColor(Theme.SURFACE_2);
                    g2.fill(fill);
                }
                break;
            case NAV_ACTIVE:
                g2.setColor(Theme.SURFACE_2);
                g2.fill(fill);
                break;
            default:
                break; // LINK has no background
        }
        g2.dispose();
        super.paint(g, c);
    }

    @Override
    protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text) {
        ButtonModel m = b.getModel();
        boolean hover = b.isEnabled() && m.isRollover();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(b.getFont());
        Color color;
        switch (style) {
            case PRIMARY:
                color = Theme.ON_ACCENT;
                break;
            case DANGER:
                color = Theme.ERR;
                break;
            case LINK:
                color = Theme.ACCENT_TEXT;
                break;
            case NAV:
                color = hover ? Theme.TEXT : Theme.MUTED;
                break;
            default:
                color = Theme.TEXT;
                break;
        }
        if (!b.isEnabled()) {
            color = new Color(color.getRed(), color.getGreen(), color.getBlue(), 128);
        }
        g2.setColor(color);
        FontMetrics fm = g2.getFontMetrics();
        int x = textRect.x;
        int y = textRect.y + fm.getAscent();
        g2.drawString(text, x, y);
        if (style == Style.LINK) {
            g2.drawLine(x, y + 2, x + fm.stringWidth(text), y + 2);
        }
        g2.dispose();
    }

    private static Color lighter(Color c) {
        return new Color(Math.min(255, c.getRed() + 12), Math.min(255, c.getGreen() + 12), Math.min(255, c.getBlue() + 12));
    }

    private static Color darker(Color c) {
        return new Color(Math.max(0, c.getRed() - 25), Math.max(0, c.getGreen() - 25), Math.max(0, c.getBlue() - 25));
    }
}
