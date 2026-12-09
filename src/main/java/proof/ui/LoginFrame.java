package proof.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.FlowLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import proof.service.AuthService;
import proof.service.LoginResult;

/**
 * The sign-in screen: navy brand panel on the left, the form on the right.
 * The component names match the build guide (txtUsername, pwdPassword, btnSignIn, lblMessage),
 * so the same controller code works if this form is rebuilt in NetBeans Design View.
 */
public class LoginFrame extends JFrame {

    private static final int FORM_WIDTH = 400;

    private final AuthService authService = new AuthService();

    private JLabel lblTitle;
    private JLabel lblIntro;
    private JLabel lblMessage;
    private JLabel lblUsername;
    private JLabel lblPassword;
    private JTextField txtUsername;
    private JPasswordField pwdPassword;
    private JButton btnSignIn;
    private JButton btnCreateAccount;

    public LoginFrame() {
        Theme.install();
        setTitle("Proof - Log in");
        setIconImage(Theme.appIcon());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        initComponents();
        Theme.apply(getRootPane());
        styleExtras();
        getRootPane().setDefaultButton(btnSignIn);
        setSize(1100, 680);
        setMinimumSize(new Dimension(900, 640));
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        JPanel root = new JPanel(new GridBagLayout());
        setContentPane(root);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.weightx = 5;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        BrandPanel brand = new BrandPanel();
        brand.setPreferredSize(new Dimension(420, 600));
        root.add(brand, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.weightx = 7;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        root.add(buildFormSide(), right);
    }

    private JPanel buildFormSide() {
        JPanel side = new JPanel(new GridBagLayout());
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(FORM_WIDTH, 590));

        lblTitle = new JLabel("Log in");
        lblIntro = new JLabel();
        lblMessage = new JLabel();
        lblUsername = new JLabel("Username");
        lblPassword = new JLabel("Password");
        txtUsername = new JTextField();
        pwdPassword = new JPasswordField();
        btnSignIn = new JButton("Log in");
        btnCreateAccount = new JButton("Create an account");

        form.add(left(lblTitle));
        form.add(Box.createVerticalStrut(8));
        form.add(left(lblIntro));
        form.add(Box.createVerticalStrut(22));
        form.add(left(lblMessage));
        form.add(Box.createVerticalStrut(0));
        form.add(left(lblUsername));
        form.add(Box.createVerticalStrut(6));
        form.add(fullWidth(txtUsername));
        form.add(Box.createVerticalStrut(16));
        form.add(left(lblPassword));
        form.add(Box.createVerticalStrut(6));
        form.add(fullWidth(pwdPassword));
        form.add(Box.createVerticalStrut(22));
        form.add(fullWidth(btnSignIn));
        form.add(Box.createVerticalStrut(18));

        JPanel switchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        switchRow.add(new JLabel("New to Proof?"));
        switchRow.add(Box.createHorizontalStrut(6));
        switchRow.add(btnCreateAccount);
        form.add(left(switchRow));
        form.add(Box.createVerticalStrut(26));
        form.add(fullWidth(new JSeparator()));
        form.add(Box.createVerticalStrut(18));

        JLabel demoTitle = new JLabel("Exploring? Log in as a demo user:");
        demoTitle.setName("demoTitle");
        form.add(left(demoTitle));
        form.add(Box.createVerticalStrut(10));
        JPanel demoGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        demoGrid.add(demoButton("Platform Admin", "platform_admin"));
        demoGrid.add(demoButton("Trust and Safety", "safety_admin"));
        demoGrid.add(demoButton("Business Owner", "owner_maria"));
        demoGrid.add(demoButton("Student", "student_ava"));
        form.add(fullWidth(demoGrid));

        side.add(form, new GridBagConstraints());
        btnSignIn.addActionListener(e -> signIn());
        btnCreateAccount.addActionListener(e -> createAccount());
        return side;
    }

    private JButton demoButton(String label, String username) {
        JButton b = new JButton(label);
        b.setName("demo-" + username);
        b.addActionListener(e -> {
            txtUsername.setText(username);
            pwdPassword.setText("Proof@123");
            signIn();
        });
        return b;
    }

    private static <T extends Component> T left(T c) {
        ((javax.swing.JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static <T extends Component> T fullWidth(T c) {
        javax.swing.JComponent jc = (javax.swing.JComponent) c;
        jc.setAlignmentX(Component.LEFT_ALIGNMENT);
        jc.setMaximumSize(new Dimension(Integer.MAX_VALUE, jc.getPreferredSize().height));
        return c;
    }

    /** Things Theme.apply() cannot know: which buttons are secondary, headings, the alert box. */
    private void styleExtras() {
        Theme.heading(lblTitle, 32);
        Theme.muted(lblIntro);
        Theme.wrap(lblIntro, "Use the username and password for your Proof account.", FORM_WIDTH);
        Theme.alert(lblMessage);
        Theme.link(btnCreateAccount);
        lblUsername.setFont(Theme.bodyBold(15));
        lblPassword.setFont(Theme.bodyBold(15));
        for (Component c : findDemoComponents()) {
            if (c instanceof JButton) {
                Theme.secondary((JButton) c);
            } else if (c instanceof JLabel) {
                Theme.muted((JLabel) c);
                c.setFont(Theme.body(14));
            }
        }
        txtUsername.setPreferredSize(new Dimension(FORM_WIDTH, 44));
        pwdPassword.setPreferredSize(new Dimension(FORM_WIDTH, 44));
        txtUsername.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pwdPassword.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnSignIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnSignIn.getPreferredSize().height));
    }

    private java.util.List<Component> findDemoComponents() {
        java.util.List<Component> found = new java.util.ArrayList<>();
        collect(getRootPane(), found);
        return found;
    }

    private static void collect(Component c, java.util.List<Component> out) {
        String name = c.getName();
        if (name != null && (name.startsWith("demo-") || name.equals("demoTitle"))) {
            out.add(c);
        }
        if (c instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) c).getComponents()) {
                collect(child, out);
            }
        }
    }

    // ---------- Behaviour ----------

    private void createAccount() {
        RegisterDialog dialog = new RegisterDialog(this);
        dialog.setVisible(true);
        String created = dialog.getCreatedUsername();
        if (created != null) {
            txtUsername.setText(created);
            pwdPassword.setText("");
            Theme.showAlert(lblMessage, "Your account is ready. Log in with your new password.", Theme.Kind.OK,
                    FORM_WIDTH - 30);
            pwdPassword.requestFocusInWindow();
        }
    }

    private void signIn() {
        final String username = txtUsername.getText();
        final String password = new String(pwdPassword.getPassword());
        btnSignIn.setEnabled(false);
        btnSignIn.setText("Logging in...");
        Theme.showAlert(lblMessage, null, Theme.Kind.ERR, FORM_WIDTH - 30);
        // The database call runs off the screen thread, so the window never freezes.
        new SwingWorker<LoginResult, Void>() {
            @Override
            protected LoginResult doInBackground() {
                return authService.login(username, password);
            }

            @Override
            protected void done() {
                btnSignIn.setEnabled(true);
                btnSignIn.setText("Log in");
                try {
                    LoginResult result = get();
                    if (result.isSuccess()) {
                        new MainFrame(result.getUser(), result.getMessage()).setVisible(true);
                        dispose();
                    } else {
                        Theme.showAlert(lblMessage, result.getMessage(), Theme.Kind.ERR, FORM_WIDTH - 30);
                        pwdPassword.setText("");
                        pwdPassword.requestFocusInWindow();
                    }
                } catch (Exception e) {
                    Theme.showAlert(lblMessage, "Something went wrong. Please try again.", Theme.Kind.ERR,
                            FORM_WIDTH - 30);
                }
                revalidate();
                repaint();
            }
        }.execute();
    }
}
