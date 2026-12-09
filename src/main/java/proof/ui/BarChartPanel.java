package proof.ui;

import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;

/**
 * A small bar chart drawn with Java 2D (no chart library needed). Used on Approve Projects to show
 * how many projects are in each status. Each bar takes the colour of that status's pill.
 */
class BarChartPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Map<String, Integer> values = new LinkedHashMap<>();

    BarChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(300, 150));
    }

    /** Replaces the bars. The map keeps its order: the first entry is drawn on the left. */
    void setValues(Map<String, Integer> newValues) {
        values.clear();
        values.putAll(newValues);
        repaint();
    }

    List<String> labels() {
        return new ArrayList<>(values.keySet());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int labelH = 22;
        int topPad = 22;
        int baseY = h - labelH;
        int max = 1;
        for (int v : values.values()) {
            max = Math.max(max, v);
        }
        g2.setColor(Theme.LINE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(0, baseY, w, baseY);
        int n = Math.max(values.size(), 1);
        int slot = w / n;
        int barW = Math.min(46, slot - 16);
        int i = 0;
        for (Map.Entry<String, Integer> e : values.entrySet()) {
            int cx = i * slot + slot / 2;
            int barH = (int) Math.round((baseY - topPad) * (e.getValue() / (double) max));
            Theme.Kind kind = Theme.kindOfStatus(e.getKey());
            int x = cx - barW / 2;
            if (e.getValue() > 0) {
                g2.setColor(Theme.fg(kind));
                g2.fill(new RoundRectangle2D.Float(x, baseY - barH, barW, barH + 6, 10, 10));
                g2.setColor(Theme.SURFACE);
                g2.fillRect(x - 1, baseY, barW + 2, 8);
                g2.setColor(Theme.LINE);
                g2.drawLine(x - 1, baseY, x + barW + 1, baseY);
            }
            g2.setFont(Theme.bodyBold(14));
            FontMetrics fm = g2.getFontMetrics();
            String count = String.valueOf(e.getValue());
            g2.setColor(Theme.TEXT);
            g2.drawString(count, cx - fm.stringWidth(count) / 2, baseY - barH - 6);
            g2.setFont(Theme.body(12));
            fm = g2.getFontMetrics();
            String label = e.getKey().charAt(0) + e.getKey().substring(1).toLowerCase();
            g2.setColor(Theme.MUTED);
            g2.drawString(label, cx - fm.stringWidth(label) / 2, h - 6);
            i++;
        }
        g2.dispose();
    }
}
