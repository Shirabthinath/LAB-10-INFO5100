package proof.ui;

import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import proof.model.User;
import proof.role.RoleType;
import proof.service.UserService;

/** The Platform Admin's Add User / Edit User dialog. */
class UserDialog extends FormDialog {

    private static final long serialVersionUID = 1L;

    private final User actor;
    private final User existing;   // null when adding
    private final UserService users;
    private final JTextField txtFullName = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JTextField txtUsername = new JTextField();
    private final JPasswordField pwdPassword = new JPasswordField();
    private final JComboBox<RoleType> cmbRole = new JComboBox<>(RoleType.values());
    private final JComboBox<String> cmbVerified = new JComboBox<>(new String[] {"Yes", "No"});
    private final JButton btnSave = new JButton();
    private boolean saved;
    private User result;

    UserDialog(Window owner, User actor, User existing, UserService users) {
        super(owner, existing == null ? "Add user" : "Edit user",
                "The organization is set from the role: students join Student Developers, owners join Local Business Owners, admins have none.",
                400);
        this.actor = actor;
        this.existing = existing;
        this.users = users;

        cmbRole.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                String text = value instanceof RoleType ? ((RoleType) value).getDisplayName() : String.valueOf(value);
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });

        if (existing != null) {
            txtFullName.setText(existing.getFullName());
            txtEmail.setText(existing.getEmail());
            txtUsername.setText(existing.getUsername());
            txtUsername.setEditable(false);
            cmbRole.setSelectedItem(existing.getRoleType());
            cmbVerified.setSelectedIndex(existing.isVerified() ? 0 : 1);
        } else {
            cmbRole.setSelectedItem(RoleType.STUDENT);
        }
        btnSave.setText(existing == null ? "Create user" : "Save changes");
        btnSave.addActionListener(e -> save());

        JPanel form = Ui.column(12,
                Ui.labeled("Full name", txtFullName),
                Ui.labeled("Email", txtEmail),
                Ui.row(12, Ui.flex(Ui.labeled("Username", txtUsername)),
                        Ui.flex(Ui.labeled(existing == null ? "Password" : "New password (optional)", pwdPassword))),
                Ui.row(12, Ui.flex(Ui.labeled("Role", cmbRole)), Ui.flex(Ui.labeled("Verified", cmbVerified))));
        build(form, btnSave, new JButton("Cancel"));
    }

    private void save() {
        RoleType role = (RoleType) cmbRole.getSelectedItem();
        boolean verified = cmbVerified.getSelectedIndex() == 0;
        String password = new String(pwdPassword.getPassword());
        boolean ok = attempt(() -> {
            if (existing == null) {
                result = users.createByAdmin(actor, txtFullName.getText(), txtEmail.getText(),
                        txtUsername.getText(), password, role, verified);
            } else {
                result = users.update(actor, existing.getId(), txtFullName.getText(), txtEmail.getText(),
                        role, verified, password);
            }
        });
        if (ok) {
            saved = true;
            dispose();
        }
    }

    boolean isSaved() {
        return saved;
    }

    User getResult() {
        return result;
    }
}
