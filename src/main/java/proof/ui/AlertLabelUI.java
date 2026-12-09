package proof.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicLabelUI;

/** A label that draws a rounded background in its own background colour (error and notice boxes). */
final class AlertLabelUI extends BasicLabelUI {
    @Override
    public void update(Graphics g, JComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(c.getBackground());
        g2.fill(new RoundRectangle2D.Float(0, 0, c.getWidth(), c.getHeight(), 24, 24));
        g2.dispose();
        paint(g, c);
    }
}
