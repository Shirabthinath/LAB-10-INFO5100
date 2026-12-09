package proof.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

/** Tables, scroll panes and scroll bars in the Proof look. */
final class TableStyle {

    private TableStyle() {
    }

    static void install(JTable t) {
        t.setRowHeight(46);
        t.setShowHorizontalLines(true);
        t.setShowVerticalLines(false);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setGridColor(Theme.LINE);
        t.setFont(Theme.body(15));
        t.setForeground(Theme.TEXT);
        t.setBackground(Theme.SURFACE);
        t.setSelectionBackground(Theme.ACCENT_SOFT);
        t.setSelectionForeground(Theme.TEXT);
        t.setFillsViewportHeight(true);
        t.setFocusable(true);
        CellRenderer renderer = new CellRenderer();
        // Registered by class, so they still apply after setModel() rebuilds the columns.
        t.setDefaultRenderer(Object.class, renderer);
        t.setDefaultRenderer(Number.class, renderer);
        JTableHeader header = t.getTableHeader();
        if (header != null) {
            header.setDefaultRenderer(new HeaderRenderer());
            header.setReorderingAllowed(false);
            header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
            header.setBackground(Theme.SURFACE_2);
        }
    }

    static void styleScroll(JScrollPane sp) {
        boolean forTextArea = sp.getViewport().getView() instanceof JTextArea;
        sp.setOpaque(false);
        sp.getViewport().setBackground(Theme.SURFACE);
        if (forTextArea) {
            sp.setBorder(new RoundedLineBorder());
        } else {
            sp.setBorder(new LineBorder(Theme.LINE, 1));
        }
        sp.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new ThinScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(12, 12));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(12, 12));
        sp.getVerticalScrollBar().setOpaque(false);
        sp.getHorizontalScrollBar().setOpaque(false);
    }

    /** Rounded 1px border used around multi-line text areas. */
    static final class RoundedLineBorder implements Border {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.SURFACE);
            g2.fill(new RoundRectangle2D.Float(x, y, w, h, 20, 20));
            boolean focus = c instanceof JScrollPane && ((JScrollPane) c).getViewport().getView() != null
                    && ((JScrollPane) c).getViewport().getView().hasFocus();
            g2.setColor(focus ? Theme.ACCENT : Theme.LINE);
            g2.setStroke(new java.awt.BasicStroke(focus ? 2f : 1f));
            g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, 20, 20));
            g2.dispose();
        }

        @Override
        public java.awt.Insets getBorderInsets(Component c) {
            return new java.awt.Insets(4, 4, 4, 4);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }
    }

    /** Light header: warm grey, small bold text, no borders. */
    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        HeaderRenderer() {
            setHorizontalAlignment(SwingConstants.LEFT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(Theme.bodyBold(13));
            setForeground(Theme.MUTED);
            setBackground(Theme.SURFACE_2);
            setOpaque(true);
            setBorder(new EmptyBorder(0, 14, 0, 14));
            return this;
        }
    }

    /** Plain cells with padding, and a coloured pill in any column titled "Status". */
    private static final class CellRenderer extends DefaultTableCellRenderer {
        private final PillCell pill = new PillCell();

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            Color rowColor = isSelected ? Theme.ACCENT_SOFT : Theme.SURFACE;
            setBackground(rowColor);
            setForeground(Theme.TEXT);
            setBorder(new EmptyBorder(0, 14, 0, 14));
            setHorizontalAlignment(SwingConstants.LEFT);
            String name = table.getColumnName(column);
            if (value != null && "Status".equalsIgnoreCase(name)) {
                pill.set(value.toString(), rowColor);
                return pill;
            }
            return this;
        }
    }

    /** The coloured chip drawn inside a table cell. */
    private static final class PillCell extends JComponent {
        private String text = "";
        private Color rowColor = Theme.SURFACE;

        void set(String text, Color rowColor) {
            this.text = text;
            this.rowColor = rowColor;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(rowColor);
            g2.fillRect(0, 0, getWidth(), getHeight());
            Theme.Kind kind = Theme.kindOfStatus(text);
            g2.setFont(Theme.bodyBold(12));
            FontMetrics fm = g2.getFontMetrics();
            int pw = fm.stringWidth(text) + 20;
            int ph = fm.getHeight() + 8;
            int x = 14;
            int y = (getHeight() - ph) / 2;
            g2.setColor(Theme.bg(kind));
            g2.fillRoundRect(x, y, pw, ph, ph, ph);
            g2.setColor(Theme.fg(kind));
            g2.drawString(text, x + 10, y + (ph - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Slim rounded scroll bar with no arrow buttons. */
    private static final class ThinScrollBarUI extends BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private static JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, java.awt.Rectangle trackBounds) {
            // transparent track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, java.awt.Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xC9C0AE));
            boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
            int arc = 8;
            if (vertical) {
                g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, arc, arc);
            } else {
                g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, arc, arc);
            }
            g2.dispose();
        }
    }
}
