package proof.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import proof.model.User;
import proof.service.UserService;

/**
 * Platform Admin: create, read, update, disable and delete accounts in both enterprises.
 * Variable names follow the build guide (tblUsers, btnAdd, btnEdit, btnDisable, btnDelete).
 */
class ManageUsersPanel extends Page {

    private static final long serialVersionUID = 1L;

    private final User actor;
    private final UserService service = new UserService();
    private final JTable tblUsers = Ui.table("ID", "Username", "Full name", "Role", "Organization", "Verified", "Active");
    private final JButton btnAdd = new JButton("Add User");
    private final JButton btnEdit = new JButton("Edit User");
    private final JButton btnDisable = new JButton("Disable");
    private final JButton btnDelete = new JButton("Delete");
    private final JLabel lblCount = Ui.hint("");
    private List<User> rows = new ArrayList<>();

    ManageUsersPanel(User actor) {
        super("Manage Users", "Create, read, update and delete accounts across both enterprises.");
        this.actor = actor;

        Theme.primary(btnAdd);
        Theme.secondary(btnEdit);
        Theme.secondary(btnDisable);
        Theme.danger(btnDelete);
        Ui.widths(tblUsers, 50, 150, 170, 200, 190, 80, 70);

        JPanel card = Ui.card(18);
        card.add(Ui.row(10, btnAdd, btnEdit, btnDisable, btnDelete, Ui.spacer(), lblCount), BorderLayout.NORTH);
        card.add(Ui.scroll(tblUsers), BorderLayout.CENTER);

        JLabel note = Ui.hint("Add and Edit open a dialog. Delete asks you to confirm. You cannot disable or delete your own account.");
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(card, BorderLayout.CENTER);
        content.add(note, BorderLayout.SOUTH);
        setContent(content);

        tblUsers.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtons();
            }
        });
        btnAdd.addActionListener(e -> add());
        btnEdit.addActionListener(e -> edit());
        btnDisable.addActionListener(e -> toggleActive());
        btnDelete.addActionListener(e -> delete());
        Theme.apply(this);
        updateButtons();
    }

    @Override
    protected void reload() {
        rows = service.listAll();
        List<Object[]> data = new ArrayList<>();
        for (User u : rows) {
            data.add(new Object[] {u.getId(), u.getUsername(), u.getFullName(), u.getRoleType().getDisplayName(),
                u.getOrganizationName() == null ? "(ecosystem level)" : u.getOrganizationName(),
                Ui.yesNo(u.isVerified()), Ui.yesNo(u.isActive())});
        }
        Ui.fill(tblUsers, data);
        lblCount.setText(rows.size() + (rows.size() == 1 ? " user" : " users"));
        updateButtons();
    }

    private User selected() {
        int i = tblUsers.getSelectedRow();
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    private void updateButtons() {
        User u = selected();
        btnEdit.setEnabled(u != null);
        btnDelete.setEnabled(u != null && u.getId() != actor.getId());
        btnDisable.setEnabled(u != null && (u.getId() != actor.getId() || !u.isActive()));
        btnDisable.setText(u != null && !u.isActive() ? "Enable" : "Disable");
    }

    private void add() {
        UserDialog dialog = new UserDialog(window(), actor, null, service);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
            success("Created the account for " + dialog.getResult().getFullName() + ".");
        }
    }

    private void edit() {
        User u = selected();
        if (u == null) {
            return;
        }
        UserDialog dialog = new UserDialog(window(), actor, u, service);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
            success("Saved the changes to " + dialog.getResult().getFullName() + ".");
        }
    }

    private void toggleActive() {
        User u = selected();
        if (u == null) {
            return;
        }
        boolean enable = !u.isActive();
        if (attempt(() -> service.setActive(actor, u.getId(), enable))) {
            refresh();
            success((enable ? "Enabled " : "Disabled ") + u.getFullName() + ".");
        }
    }

    private void delete() {
        User u = selected();
        if (u == null) {
            return;
        }
        boolean yes = Dialogs.confirm(window(), "Delete user",
                "Delete " + u.getFullName() + "? Their projects and work requests are deleted too. This cannot be undone.",
                "Delete", true);
        if (yes && attempt(() -> service.delete(actor, u.getId()))) {
            tblUsers.clearSelection();
            refresh();
            success("Deleted " + u.getFullName() + ".");
        }
    }
}
