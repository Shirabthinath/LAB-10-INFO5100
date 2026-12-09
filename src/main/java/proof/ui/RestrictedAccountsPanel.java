package proof.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import proof.model.User;
import proof.model.WorkRequest;
import proof.service.ReportService;
import proof.service.RestrictedAccount;

/**
 * Trust and Safety Admin: students who lost verification and accounts that were disabled, with a Restore button.
 * Variable names follow the build guide (tblRestricted, btnRestore).
 */
class RestrictedAccountsPanel extends Page {

    private static final long serialVersionUID = 1L;

    private final User admin;
    private final ReportService service = new ReportService();
    private final JTable tblRestricted = Ui.table("Name", "Role", "Email", "Restriction", "Report");
    private final JButton btnRestore = new JButton("Restore account");
    private final JLabel lblCount = Ui.hint("");
    private final JLabel lblDetailTitle = Ui.cardTitle("Select an account");
    private final JTextArea txtaWhy = new JTextArea();
    private final JLabel lblHelp = Ui.hint("");
    private List<RestrictedAccount> rows = new ArrayList<>();

    RestrictedAccountsPanel(User admin) {
        super("Restricted Accounts", "Students who lost verification and accounts that were disabled. Restore brings them back.");
        this.admin = admin;

        Theme.primary(btnRestore);
        Ui.widths(tblRestricted, 190, 130, 290, 200, 100);
        txtaWhy.setEditable(false);

        JPanel card = Ui.card(18);
        card.add(Ui.row(10, btnRestore, Ui.spacer(), lblCount), BorderLayout.NORTH);
        card.add(Ui.scroll(tblRestricted), BorderLayout.CENTER);

        JPanel why = Ui.card(18);
        why.add(lblDetailTitle, BorderLayout.NORTH);
        why.add(Ui.column(10, Ui.textArea(txtaWhy, 58), lblHelp), BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        content.add(card, BorderLayout.CENTER);
        content.add(why, BorderLayout.SOUTH);
        setContent(content);

        tblRestricted.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });
        btnRestore.addActionListener(e -> restore());
        Theme.apply(this);
        showSelected();
    }

    @Override
    protected void reload() {
        rows = service.listRestricted(admin);
        List<Object[]> data = new ArrayList<>();
        for (RestrictedAccount a : rows) {
            User u = a.getUser();
            data.add(new Object[] {u.getFullName(), u.getRoleType().getDisplayName(), u.getEmail(), a.getRestriction(),
                a.getReport() == null ? "-" : "#" + a.getReport().getId()});
        }
        Ui.fill(tblRestricted, data);
        lblCount.setText(rows.size() + (rows.size() == 1 ? " restricted account" : " restricted accounts"));
        showSelected();
    }

    private RestrictedAccount selected() {
        int i = tblRestricted.getSelectedRow();
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    private void showSelected() {
        RestrictedAccount a = selected();
        btnRestore.setEnabled(a != null);
        if (a == null) {
            lblDetailTitle.setText("Select an account");
            txtaWhy.setText("");
            lblHelp.setText("A restricted student can still log in and browse, but cannot send pitches.");
            return;
        }
        lblDetailTitle.setText("Why " + a.getUser().getFullName() + " is restricted");
        WorkRequest report = a.getReport();
        if (report == null) {
            txtaWhy.setText("No report is linked to this account. An admin changed it directly.");
        } else {
            txtaWhy.setText("Report #" + report.getId() + " from " + report.getSenderName() + ": " + report.getMessage()
                    + "\nResolution: " + (report.getResolution() == null ? "" : report.getResolution()));
        }
        txtaWhy.setCaretPosition(0);
        lblHelp.setText("Restore sets the account active again, and verified again if it is a student.");
    }

    private void restore() {
        RestrictedAccount a = selected();
        if (a == null) {
            return;
        }
        if (attempt(() -> service.restore(admin, a.getUser().getId()))) {
            tblRestricted.clearSelection();
            refresh();
            success("Restored " + a.getUser().getFullName() + ".");
        }
    }
}
