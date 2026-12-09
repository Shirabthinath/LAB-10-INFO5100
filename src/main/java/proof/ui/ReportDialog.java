package proof.ui;

import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import proof.model.User;
import proof.service.ReportService;

/**
 * "Report a user": sends a REPORT work request to Trust and Safety (it crosses the two enterprises).
 * Opened from Review Pitches (owner reports a student) and Browse Projects (student reports an owner).
 * Variable names follow the build guide (lblSubject, cmbReason, txtaDetails, btnSend).
 */
class ReportDialog extends FormDialog {

    private static final long serialVersionUID = 1L;
    private static final int WIDTH = 400;

    private final ReportService service = new ReportService();
    private final User reporter;
    private final int subjectId;
    private final JTextField lblSubject = new JTextField();
    private final JComboBox<String> cmbReason = new JComboBox<>(ReportService.REASONS.toArray(new String[0]));
    private final JTextArea txtaDetails = new JTextArea();
    private final JButton btnSend = new JButton("Send report");
    private boolean sent;

    ReportDialog(Window owner, User reporter, int subjectId, String subjectName, String subjectRole) {
        super(owner, "Report a user", "Tell Trust and Safety what happened. They will review it and decide what to do.", WIDTH);
        this.reporter = reporter;
        this.subjectId = subjectId;

        lblSubject.setText(subjectName + " (" + subjectRole + ")");
        lblSubject.setEditable(false);
        lblSubject.setFocusable(false);
        JLabel note = new JLabel();
        Theme.alert(note);
        Theme.showAlert(note, "You can report each person once. You cannot report yourself.", Theme.Kind.WARN, WIDTH - 36);

        JPanel form = Ui.column(12,
                Ui.labeled("Reporting", lblSubject),
                Ui.labeled("Reason", cmbReason),
                Ui.labeled("Details", Ui.textArea(txtaDetails, 96)),
                note);
        btnSend.addActionListener(e -> send());
        build(form, btnSend, new JButton("Cancel"));
    }

    private void send() {
        boolean ok = attempt(() -> service.send(reporter, subjectId, (String) cmbReason.getSelectedItem(),
                txtaDetails.getText()));
        if (ok) {
            sent = true;
            dispose();
        }
    }

    boolean isSent() {
        return sent;
    }
}
