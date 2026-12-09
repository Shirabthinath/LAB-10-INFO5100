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
import proof.model.RequestStatus;
import proof.model.User;
import proof.model.WorkRequest;
import proof.service.PitchService;

/**
 * Business Owner: after the student delivers, mark the project complete and rate the work from 1 to 5.
 * Variable names follow the build guide (tblHired, cmbRating, txtaComment, btnComplete).
 */
class CompleteRatePanel extends Page {

    private static final long serialVersionUID = 1L;
    private static final String[] RATINGS = {"5 - Excellent", "4 - Good", "3 - Okay", "2 - Poor", "1 - Bad"};

    private final User owner;
    private final PitchService service = new PitchService();
    private final JTable tblHired = Ui.table("Project", "Student", "Amount", "Rating", "Status");
    private final JComboBox<String> cmbRating = new JComboBox<>(RATINGS);
    private final JTextArea txtaComment = new JTextArea();
    private final JButton btnComplete = new JButton("Mark complete and rate");
    private final JLabel lblDetail = Ui.cardTitle("Select a job");
    private final JLabel lblHelp = Ui.hint("");
    private List<WorkRequest> rows = new ArrayList<>();

    CompleteRatePanel(User owner) {
        super("Complete and Rate", "After the student delivers, mark the project complete and rate the work.");
        this.owner = owner;

        Theme.primary(btnComplete);
        Ui.widths(tblHired, 330, 170, 120, 100, 130);
        cmbRating.setPreferredSize(new java.awt.Dimension(170, 40));

        JPanel list = Ui.card(18);
        list.add(Ui.cardTitle("Your hires"), BorderLayout.NORTH);
        list.add(Ui.scroll(tblHired), BorderLayout.CENTER);

        JPanel rate = Ui.card(18);
        rate.add(lblDetail, BorderLayout.NORTH);
        JPanel fields = Ui.row(16, Ui.labeled("Rating", cmbRating),
                Ui.flex(Ui.labeled("Comment (optional)", Ui.textArea(txtaComment, 64))), btnComplete);
        rate.add(Ui.column(8, fields, lblHelp), BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        content.add(list, BorderLayout.CENTER);
        content.add(rate, BorderLayout.SOUTH);
        setContent(content);

        tblHired.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });
        btnComplete.addActionListener(e -> complete());
        Theme.apply(this);
        showSelected();
    }

    @Override
    protected void reload() {
        rows = service.listHires(owner);
        List<Object[]> data = new ArrayList<>();
        for (WorkRequest r : rows) {
            data.add(new Object[] {r.getProjectTitle(), r.getReceiverName(), Ui.money(r.getAmount()),
                r.getRating() == null ? "" : r.getRating() + " / 5", r.getStatus().name()});
        }
        Ui.fill(tblHired, data);
        showSelected();
    }

    private WorkRequest selected() {
        int i = tblHired.getSelectedRow();
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    private void showSelected() {
        WorkRequest r = selected();
        boolean ready = r != null && r.getStatus() == RequestStatus.ACCEPTED;
        btnComplete.setEnabled(ready);
        cmbRating.setEnabled(ready);
        txtaComment.setEditable(ready);
        if (r == null) {
            lblDetail.setText("Select a job");
            lblHelp.setText("Only jobs the student accepted can be completed.");
            return;
        }
        lblDetail.setText(r.getProjectTitle() + "  -  " + r.getReceiverName());
        switch (r.getStatus()) {
            case ACCEPTED:
                lblHelp.setText("Marking it complete closes the project and adds your rating to the student's profile.");
                txtaComment.setText("");
                break;
            case PENDING:
                lblHelp.setText("Waiting for " + r.getReceiverName() + " to accept the offer.");
                break;
            case COMPLETED:
                lblHelp.setText("Completed " + Ui.date(r.getResolvedAt()) + ". You rated it " + r.getRating() + " / 5.");
                txtaComment.setText(r.getResolution() == null ? "" : r.getResolution());
                break;
            default:
                lblHelp.setText(r.getReceiverName() + " declined this offer.");
                break;
        }
    }

    private void complete() {
        WorkRequest r = selected();
        if (r == null) {
            return;
        }
        int rating = 5 - cmbRating.getSelectedIndex();
        if (attempt(() -> service.complete(owner, r.getId(), rating, txtaComment.getText()))) {
            refresh();
            success("Marked \"" + r.getProjectTitle() + "\" complete and rated " + r.getReceiverName() + " " + rating + " / 5.");
        }
    }
}
