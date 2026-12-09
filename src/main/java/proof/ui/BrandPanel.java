package proof.ui;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

/**
 * The navy panel on the left of the sign-in screen: wordmark, headline, short pitch and the
 * three tilted cards. Everything is painted with Java2D so it scales with the window.
 */
public class BrandPanel extends JPanel {

    private static final String HEADLINE_1 = "Try before";
    private static final String HEADLINE_2 = "you hire.";
    private static final String PITCH = "Small businesses see real work from verified students before they pay. "
            + "Students show what they can build and get hired.";
    private static final String NOTE = "INFO5100 course project";

    public BrandPanel() {
        setOpaque(true);
        setBackground(Theme.BRAND);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(Theme.BRAND); // painted here, so Theme.apply() making panels see-through cannot hide it
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        int w = getWidth();
        int h = getHeight();
        int pad = Math.max(28, Math.min(48, w / 10));

        // Wordmark
        g2.setFont(Theme.logo(30));
        FontMetrics fm = g2.getFontMetrics();
        int y = pad + fm.getAscent();
        g2.setColor(Theme.BRAND_TEXT);
        g2.drawString("Proof", pad, y);
        int px = pad + fm.stringWidth("Proof");
        g2.setColor(Theme.ACCENT);
        g2.drawString(".", px, y);

        // Headline
        float size = Math.max(34f, Math.min(58f, w * 0.115f));
        g2.setFont(Theme.logo(size));
        fm = g2.getFontMetrics();
        y += (int) (size * 1.35f);
        g2.setColor(Theme.BRAND_TEXT);
        g2.drawString(HEADLINE_1, pad, y);
        y += (int) (size * 1.04f);
        g2.drawString(HEADLINE_2, pad, y);

        // Pitch paragraph
        g2.setFont(Theme.body(16));
        fm = g2.getFontMetrics();
        g2.setColor(Theme.BRAND_MUTED);
        y += 36;
        for (String line : wrap(PITCH, fm, Math.min(w - pad * 2, 380))) {
            g2.drawString(line, pad, y);
            y += (int) (fm.getHeight() * 1.35f);
        }

        // Footer note
        g2.setFont(Theme.body(13));
        fm = g2.getFontMetrics();
        g2.setColor(Theme.BRAND_MUTED);
        int noteY = h - pad + fm.getAscent() - fm.getHeight();
        g2.drawString(NOTE, pad, noteY + 4);

        // Cards art, bottom right, as big as the space allows (max 360)
        int spaceBelow = noteY - y - 20;
        int art = Math.min(Math.min(360, (int) (w * 0.82f)), spaceBelow);
        if (art >= 140) {
            drawCards(g2, w - pad - art, noteY - 14 - art, art);
        }
        g2.dispose();
    }

    private static List<String> wrap(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String attempt = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(attempt) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(attempt);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    /** Three tilted cards, drawn on a 600 x 600 grid and scaled to {@code size}. */
    private static void drawCards(Graphics2D g, int x, int y, int size) {
        AffineTransform saved = g.getTransform();
        g.translate(x, y);
        double s = size / 600.0;
        g.scale(s, s);

        AffineTransform base = g.getTransform();
        g.rotate(Math.toRadians(-8), 220, 280);
        g.setColor(Theme.BRAND_CARD);
        g.fill(new RoundRectangle2D.Float(40, 60, 360, 440, 56, 56));
        g.setTransform(base);

        g.rotate(Math.toRadians(-2), 300, 300);
        g.setColor(Theme.BRAND_CARD_2);
        g.fill(new RoundRectangle2D.Float(120, 80, 360, 440, 56, 56));
        g.setTransform(base);

        g.rotate(Math.toRadians(5), 380, 320);
        g.setColor(Theme.ACCENT);
        g.fill(new RoundRectangle2D.Float(200, 100, 360, 440, 56, 56));
        g.setColor(withAlpha(Theme.BRAND, 217));
        g.fill(new RoundRectangle2D.Float(240, 150, 280, 24, 24, 24));
        g.setColor(withAlpha(Theme.BRAND, 128));
        g.fill(new RoundRectangle2D.Float(240, 196, 200, 24, 24, 24));
        g.setColor(withAlpha(Theme.BRAND, 46));
        g.fill(new RoundRectangle2D.Float(240, 260, 280, 160, 32, 32));
        g.setColor(Theme.BRAND);
        g.fill(new Ellipse2D.Float(440, 440, 80, 80));
        Path2D check = new Path2D.Float();
        check.moveTo(462, 480);
        check.lineTo(474, 492);
        check.lineTo(498, 466);
        g.setColor(Theme.ACCENT);
        g.setStroke(new java.awt.BasicStroke(8f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        g.draw(check);

        g.setTransform(saved);
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }
}
