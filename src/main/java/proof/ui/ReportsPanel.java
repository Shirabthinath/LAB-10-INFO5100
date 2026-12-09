package proof.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import proof.model.RequestStatus;
import proof.model.User;
import proof.model.WorkRequest;
import proof.service.ReportAction;
import proof.service.ReportService;

/**
 * Trust and Safety Admin: the work queue of REPORT requests. Dismiss a report, or act on the account it is about.
 * Variable names follow the build guide (tblReports, cmbAction, txtNote, btnTakeAction, btnDismiss).
 */
class ReportsPanel extends Page {

    private static final long serialVersionUID = 1L;

    private final User admin;
    private final ReportService service = new ReportService();
    private final JTable tblReports = Ui.table("Report", "Reporter", "About", "Reason and details", "Status");
    private final JLabel lblQueue = Ui.hint("");
    private final JLabel lblDetailTitle = Ui.cardTitle("Select a report");
    private final JTextArea txtaMessage = new JTextArea();
    private final JComboBox<ReportAction> cmbAction = new JComboBox<>();
    private final JTextField txtNote = new JTextField();
    private final JButton btnTakeAction = new JButton("Take action");
    private final JButton btnDismiss = new JButton("Dismiss report");
    private final JLabel lblHelp = Ui.hint("");
    private List<WorkRequest> rows = new ArrayList<>();

    ReportsPanel(User admin) {
        super("Reports", "Your work queue of REPORT requests. Dismiss a report, or take action on the account it is about.");
        this.admin = admin;

        Theme.primary(btnTakeAction);
        Theme.secondary(btnDismiss);
        Ui.widths(tblReports, 80, 150, 150, 480, 110);
        txtaMessage.setEditable(false);
        cmbAction.setPreferredSize(new java.awt.Dimension(250, 40));

        JPanel queue = Ui.card(18);
        queue.add(Ui.row(10, Ui.cardTitle("Report queue"), Ui.spacer(), lblQueue), BorderLayout.NORTH);
        queue.add(Ui.scroll(tblReports), BorderLayout.CENTER);

        JPanel decide = Ui.card(18);
        decide.add(lblDetailTitle, BorderLayout.NORTH);
        JPanel body = Ui.column(10,
                Ui.textArea(txtaMessage, 62),
                Ui.row(12, Ui.labeled("If you take action", cmbAction), Ui.flex(Ui.labeled("Resolution note", txtNote)),
                        btnTakeAction, btnDismiss),
                lblHelp);
        decide.add(body, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        content.add(queue, BorderLayout.CENTER);
        content.add(decide, BorderLayout.SOUTH);
        setContent(content);

        tblReports.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });
        btnTakeAction.addActionListener(e -> takeAction());
        btnDismiss.addActionListener(e -> dismiss());
        Theme.apply(this);
        showSelected();
    }

    @Override
    protected void reload() {
        rows = service.listReports(admin);
        List<Object[]> data = new ArrayList<>();
        int pending = 0;
        for (WorkRequest r : rows) {
            data.add(new Object[] {"#" + r.getId(), r.getSenderName(), r.getSubjectName(), r.getMessage(), r.getStatus().name()});
            if (r.getStatus() == RequestStatus.PENDING) {
                pending++;
            }
        }
        Ui.fill(tblReports, data);
        lblQueue.setText(pending + (pending == 1 ? " pending report" : " pending reports"));
        showSelected();
    }

    private WorkRequest selected() {
        int i = tblReports.getSelectedRow();
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    private void showSelected() {
        WorkRequest r = selected();
        cmbAction.removeAllItems();
        if (r == null) {
            lblDetailTitle.setText("Select a report");
            txtaMessage.setText("");
            lblHelp.setText("Reports come from business owners and students about each other.");
            setControls(false, false);
            return;
        }
        lblDetailTitle.setText("Report #" + r.getId() + " from " + r.getSenderName() + " about " + r.getSubjectName()
                + " (" + r.getSubjectRole().getDisplayName() + ")");
        txtaMessage.setText(r.getMessage());
        txtaMessage.setCaretPosition(0);
        if (r.getStatus() != RequestStatus.PENDING) {
            lblHelp.setText("Closed " + Ui.date(r.getResolvedAt()) + ": " + (r.getResolution() == null ? "" : r.getResolution()));
            setControls(false, false);
            return;
        }
        List<ReportAction> actions = service.actionsFor(r);
        for (ReportAction a : actions) {
            cmbAction.addItem(a);
        }
        lblHelp.setText(actions.isEmpty()
                ? "That account is already restricted, so only Dismiss is available."
                : "Taking action closes the report as APPROVED. Dismissing closes it as REJECTED and leaves the account alone.");
        setControls(!actions.isEmpty(), true);
    }

    private void setControls(boolean canAct, boolean canDismiss) {
        cmbAction.setEnabled(canAct);
        txtNote.setEnabled(canAct || canDismiss);
        btnTakeAction.setEnabled(canAct);
        btnDismiss.setEnabled(canDismiss);
    }

    private void takeAction() {
        WorkRequest r = selected();
        ReportAction action = (ReportAction) cmbAction.getSelectedItem();
        if (r == null || action == null) {
            return;
        }
        boolean ok = attempt(() -> service.takeAction(admin, r.getId(), action, txtNote.getText()));
        refresh();
        if (ok) {
            txtNote.setText("");
            success("Report #" + r.getId() + " closed: " + action.getResolution().toLowerCase() + " for " + r.getSubjectName() + ".");
        }
    }

    private void dismiss() {
        WorkRequest r = selected();
        if (r == null) {
            return;
        }
        boolean ok = attempt(() -> service.dismiss(admin, r.getId(), txtNote.getText()));
        refresh();
        if (ok) {
            txtNote.setText("");
            success("Report #" + r.getId() + " dismissed. " + r.getSubjectName() + " is unchanged.");
        }
    }
}
