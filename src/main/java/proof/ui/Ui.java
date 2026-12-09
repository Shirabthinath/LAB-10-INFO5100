package proof.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** Small layout and formatting helpers shared by all the screens, so each screen stays short. */
final class Ui {

    private static final String FLEX = "proof.flex";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy");

    private Ui() {
    }

    /** A white rounded card. Put the content inside with a BorderLayout or any layout. */
    static JPanel card(int padding) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        Theme.card(p, padding);
        return p;
    }

    /** A small bold label for a form field. */
    static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        Theme.keep(l);
        l.setFont(Theme.bodyBold(13));
        l.setForeground(Theme.TEXT);
        return l;
    }

    /** A grey explanation line. */
    static JLabel hint(String text) {
        JLabel l = new JLabel(text);
        Theme.keep(l);
        l.setFont(Theme.body(13));
        l.setForeground(Theme.MUTED);
        return l;
    }

    /** A bold card title. */
    static JLabel cardTitle(String text) {
        JLabel l = new JLabel(text);
        Theme.keep(l);
        l.setFont(Theme.bodyBold(16));
        l.setForeground(Theme.TEXT);
        return l;
    }

    /** A label above a component (a form field). */
    static JPanel labeled(String label, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        p.add(fieldLabel(label), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    /** Marks a component that should take the spare width in a {@link #row}. */
    static <T extends JComponent> T flex(T c) {
        c.putClientProperty(FLEX, Boolean.TRUE);
        return c;
    }

    /** An empty flexible gap: pushes the components after it to the right end of a {@link #row}. */
    static JComponent spacer() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        return flex(p);
    }

    /** Components side by side, bottoms aligned. Components marked with {@link #flex} share the spare width. */
    static JPanel row(int gap, Component... comps) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        for (int i = 0; i < comps.length; i++) {
            boolean flex = comps[i] instanceof JComponent && ((JComponent) comps[i]).getClientProperty(FLEX) != null;
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = i;
            gc.gridy = 0;
            gc.weightx = flex ? 1 : 0;
            gc.fill = flex ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE;
            gc.anchor = GridBagConstraints.SOUTH;
            gc.insets = new Insets(0, i == 0 ? 0 : gap, 0, 0);
            p.add(comps[i], gc);
        }
        return p;
    }

    /** Components stacked top to bottom, each as wide as the panel. */
    static JPanel column(int gap, Component... comps) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        for (int i = 0; i < comps.length; i++) {
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = 0;
            gc.gridy = i;
            gc.weightx = 1;
            gc.fill = GridBagConstraints.HORIZONTAL;
            gc.anchor = GridBagConstraints.NORTH;
            gc.insets = new Insets(i == 0 ? 0 : gap, 0, 0, 0);
            p.add(comps[i], gc);
        }
        return p;
    }

    /** A wrapped multi-line text area inside a rounded scroll pane. */
    static JScrollPane textArea(JTextArea area, int heightPx) {
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(100, heightPx));
        return sp;
    }

    /** A read-only table: the user selects rows but cannot type into cells. */
    static JTable table(String... columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable t = new JTable(model);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.table(t);
        t.setRowHeight(42);
        return t;
    }

    static JScrollPane scroll(JTable t) {
        JScrollPane sp = new JScrollPane(t);
        Theme.scroll(sp);
        return sp;
    }

    static void widths(JTable t, int... widths) {
        for (int i = 0; i < widths.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    static DefaultTableModel model(JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    /** Replaces all the rows, keeping the selection on the same row number when it still exists. */
    static void fill(JTable t, java.util.List<Object[]> rows) {
        int selected = t.getSelectedRow();
        DefaultTableModel m = model(t);
        m.setRowCount(0);
        for (Object[] r : rows) {
            m.addRow(r);
        }
        if (selected >= 0 && selected < m.getRowCount()) {
            t.setRowSelectionInterval(selected, selected);
        }
    }

    static String money(BigDecimal amount) {
        return amount == null ? "" : String.format("$%,.2f", amount);
    }

    static String date(LocalDateTime when) {
        return when == null ? "" : DATE.format(when);
    }

    static String yesNo(boolean value) {
        return value ? "Yes" : "No";
    }

    static javax.swing.border.Border pad(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }
}
