package proof.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import proof.model.User;
import proof.role.Role;
import proof.role.RoleType;

/**
 * The window every role sees after logging in. The top bar and its menu come from the user's Role,
 * so the Platform Admin, Trust and Safety Admin, Business Owner and Student each get their own screens.
 * The centre is a CardLayout that shows one panel per menu item.
 */
public class MainFrame extends JFrame {

    private final User user;
    private final Role role;
    private final CardLayout cards = new CardLayout();
    private final JPanel pnlContent = new JPanel(cards);
    private final List<JButton> navButtons = new ArrayList<>();
    private final List<String> menuItems;

    public MainFrame(User user, String notice) {
        Theme.install();
        this.user = user;
        this.role = user.getRole();
        this.menuItems = role.getMenuItems();
        setTitle("Proof - " + role.getWorkAreaTitle());
        setIconImage(Theme.appIcon());
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        setContentPane(root);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        body.setOpaque(false);
        if (notice != null && !notice.trim().isEmpty()) {
            JLabel lblNotice = new JLabel();
            Theme.alert(lblNotice);
            Theme.showAlert(lblNotice, notice, Theme.Kind.WARN, 900);
            body.add(lblNotice, BorderLayout.NORTH);
        }
        pnlContent.setOpaque(false);
        for (String item : menuItems) {
            pnlContent.add(createPanelFor(item), item);
        }
        body.add(pnlContent, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        Theme.apply(getRootPane());
        restyleHeader();
        if (!menuItems.isEmpty()) {
            show(menuItems.get(0));
        }
        setSize(1180, 760);
        setMinimumSize(new Dimension(960, 600));
        setLocationRelativeTo(null);
    }

    /**
     * One screen per menu item, built for the signed-in user. Every screen is a Page that reloads
     * its data each time it is opened.
     */
    private JComponent createPanelFor(String item) {
        switch (item) {
            case "Manage Users":
                return new ManageUsersPanel(user);
            case "Approve Projects":
                return new ApproveProjectsPanel(user);
            case "Reports":
                return new ReportsPanel(user);
            case "Restricted Accounts":
                return new RestrictedAccountsPanel(user);
            case "My Projects":
                return new MyProjectsPanel(user);
            case "Review Pitches":
                return new ReviewPitchesPanel(user);
            case "Complete and Rate":
                return new CompleteRatePanel(user);
            case "Browse Projects":
                return new BrowseProjectsPanel(user);
            case "My Pitches and Offers":
                return new PitchesOffersPanel(user);
            default:
                throw new IllegalArgumentException("No screen for menu item: " + item);
        }
    }

    // ---------- Header ----------

    private JPanel header;
    private JButton btnLogout;

    private JPanel buildHeader() {
        header = new JPanel(new BorderLayout(24, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Theme.SURFACE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Theme.LINE);
                g2.fillRect(0, getHeight() - 1, getWidth(), 1);
                g2.dispose();
            }
        };
        header.setBorder(BorderFactory.createEmptyBorder(10, 24, 11, 24));
        header.setOpaque(false);

        JPanel leftSide = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        leftSide.setOpaque(false);
        JLabel logo = new JLabel("<html>Proof<font color='#F26B1D'>.</font></html>");
        logo.setFont(Theme.logo(24));
        logo.setForeground(Theme.TEXT);
        Theme.keep(logo);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 18));
        leftSide.add(logo);
        for (String item : menuItems) {
            JButton b = new JButton(item);
            b.addActionListener(e -> show(item));
            navButtons.add(b);
            leftSide.add(b);
        }
        header.add(leftSide, BorderLayout.WEST);

        JPanel rightSide = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightSide.setOpaque(false);
        JLabel lblName = new JLabel(firstName(user.getFullName()));
        lblName.setFont(Theme.bodyBold(15));
        lblName.setForeground(Theme.TEXT);
        Theme.keep(lblName);
        rightSide.add(lblName);
        rightSide.add(statusPill());
        btnLogout = new JButton("Log out");
        btnLogout.addActionListener(e -> logout());
        rightSide.add(btnLogout);
        header.add(rightSide, BorderLayout.EAST);
        return header;
    }

    private PillLabel statusPill() {
        RoleType type = user.getRoleType();
        if (type == RoleType.STUDENT) {
            return user.isVerified()
                    ? new PillLabel("✓ Verified student", Theme.Kind.OK)
                    : new PillLabel("Not verified", Theme.Kind.WARN);
        }
        return new PillLabel(type.getDisplayName(), type == RoleType.BUSINESS_OWNER ? Theme.Kind.OK : Theme.Kind.ACCENT);
    }

    private void restyleHeader() {
        Theme.link(btnLogout);
        for (JButton b : navButtons) {
            Theme.nav(b, false);
        }
    }

    private void show(String item) {
        cards.show(pnlContent, item);
        for (java.awt.Component c : pnlContent.getComponents()) {
            if (c instanceof Page && c.isVisible()) {
                ((Page) c).shown();
            }
        }
        for (int i = 0; i < navButtons.size(); i++) {
            Theme.nav(navButtons.get(i), menuItems.get(i).equals(item));
        }
        header.revalidate();
        header.repaint();
    }

    private void logout() {
        new LoginFrame().setVisible(true);
        dispose();
    }

    private static String firstName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "";
        }
        return fullName.trim().split("\\s+")[0];
    }

    /** Used by screenshots and tests to read the current colour behind the header. */
    Color headerColor() {
        return Theme.SURFACE;
    }
}
