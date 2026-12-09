package proof.ui;

import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import proof.role.RoleType;
import proof.service.UserService;

/**
 * "Create account": public sign-up for a Student or a Business Owner.
 * A student's college email is checked here and passing it verifies the student at once.
 * Component names follow the build guide (txtFullName, txtEmail, txtUsername, pwdPassword, pwdConfirm, cmbRole, btnCreate).
 */
class RegisterDialog extends FormDialog {

    private static final long serialVersionUID = 1L;
    private static final int WIDTH = 400;

    private final UserService users;
    private final JTextField txtFullName = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JTextField txtUsername = new JTextField();
    private final JPasswordField pwdPassword = new JPasswordField();
    private final JPasswordField pwdConfirm = new JPasswordField();
    private final JComboBox<String> cmbRole = new JComboBox<>(new String[] {"Student", "Business Owner"});
    private final JLabel lblNote = new JLabel();
    private final JButton btnCreate = new JButton("Create account");
    private String createdUsername;

    RegisterDialog(Window owner) {
        this(owner, new UserService());
    }

    RegisterDialog(Window owner, UserService users) {
        super(owner, "Create account", "Choose how you will use Proof. Each side has its own screens.", WIDTH);
        this.users = users;

        Theme.alert(lblNote);
        JPanel form = Ui.column(12,
                Ui.labeled("Full name", txtFullName),
                Ui.labeled("Email", txtEmail),
                Ui.labeled("Username", txtUsername),
                Ui.row(12, Ui.flex(Ui.labeled("Password (8+ characters)", pwdPassword)),
                        Ui.flex(Ui.labeled("Confirm password", pwdConfirm))),
                Ui.labeled("I am a", cmbRole),
                lblNote);
        showNote();
        cmbRole.addActionListener(e -> {
            showNote();
            repack();
        });
        btnCreate.addActionListener(e -> create());
        build(form, btnCreate, new JButton("Cancel"));
    }

    private void showNote() {
        String text = cmbRole.getSelectedIndex() == 0
                ? "Students need a college email (.edu). It is checked when you create the account, and you are verified right away."
                : "Business owners can use any email. The Platform Admin approves each project before students see it.";
        Theme.showAlert(lblNote, text, Theme.Kind.WARN, WIDTH - 36);
    }

    private void create() {
        RoleType role = cmbRole.getSelectedIndex() == 0 ? RoleType.STUDENT : RoleType.BUSINESS_OWNER;
        String username = txtUsername.getText().trim();
        boolean ok = attempt(() -> users.register(txtFullName.getText(), txtEmail.getText(), username,
                new String(pwdPassword.getPassword()), new String(pwdConfirm.getPassword()), role));
        if (ok) {
            createdUsername = username;
            dispose();
        }
    }

    /** The username of the account that was created, or null if the person cancelled. */
    String getCreatedUsername() {
        return createdUsername;
    }
}
