package proof.ui;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import proof.model.Project;
import proof.model.ProjectStatus;
import proof.model.RequestStatus;
import proof.model.User;
import proof.model.WorkRequest;
import proof.service.PitchService;
import proof.service.ProjectService;

/**
 * Business Owner: compare the pitches for one project, open the student's work, and hire the best fit.
 * Variable names follow the build guide (cmbProject, tblPitches, btnOpenLink, btnReject, txtAmount, btnHire).
 */
class ReviewPitchesPanel extends Page {

    private static final long serialVersionUID = 1L;

    /** One entry of the project drop-down. */
    private static final class Choice {
        final Project project;

        Choice(Project project) {
            this.project = project;
        }

        @Override
        public String toString() {
            return project.getTitle() + " (" + Ui.money(project.getBudget()) + ")  -  " + project.getStatus().name();
        }
    }

    private final User owner;
    private final ProjectService projectService = new ProjectService();
    private final PitchService pitchService = new PitchService();
    private final JComboBox<Choice> cmbProject = new JComboBox<>();
    private final JTable tblPitches = Ui.table("Student", "Verified", "Rating", "Pitch message", "Link", "Status");
    private final JButton btnOpenLink = new JButton("Open link");
    private final JButton btnReject = new JButton("Reject pitch");
    private final JButton btnReport = new JButton("Report student");
    private final JTextField txtAmount = new JTextField(9);
    private final JButton btnHire = new JButton("Hire selected student");
    private final JTextArea txtaPitch = new JTextArea();
    private final JLabel lblCount = Ui.hint("");
    private final JLabel lblHelp = Ui.hint("");
    private List<WorkRequest> rows = new ArrayList<>();
    private boolean loading;

    ReviewPitchesPanel(User owner) {
        super("Review Pitches", "Compare student pitches for one project, open their work, and hire the best fit.");
        this.owner = owner;

        Theme.secondary(btnOpenLink);
        Theme.danger(btnReject);
        Theme.secondary(btnReport);
        Theme.primary(btnHire);
        Ui.widths(tblPitches, 150, 80, 90, 330, 230, 100);

        JPanel card = Ui.card(18);
        card.add(Ui.row(12, Ui.fieldLabel("Project"), Ui.flex(cmbProject), lblCount), BorderLayout.NORTH);
        card.add(Ui.scroll(tblPitches), BorderLayout.CENTER);
        txtaPitch.setEditable(false);
        JPanel actions = Ui.column(8,
                Ui.labeled("Full pitch message", Ui.textArea(txtaPitch, 62)),
                Ui.row(10, btnOpenLink, btnReject, btnReport, Ui.spacer(),
                        Ui.labeled("Agreed amount (CAD)", txtAmount), btnHire),
                lblHelp);
        card.add(actions, BorderLayout.SOUTH);
        setContent(card);

        cmbProject.addActionListener(e -> {
            if (!loading) {
                loadPitches();
            }
        });
        tblPitches.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtons();
            }
        });
        btnOpenLink.addActionListener(e -> openLink());
        btnReject.addActionListener(e -> reject());
        btnReport.addActionListener(e -> report());
        btnHire.addActionListener(e -> hire());
        Theme.apply(this);
        updateButtons();
    }

    @Override
    protected void reload() {
        Choice previous = (Choice) cmbProject.getSelectedItem();
        loading = true;
        try {
            cmbProject.removeAllItems();
            Choice toSelect = null;
            for (Project p : projectService.listMine(owner)) {
                if (p.getStatus() == ProjectStatus.APPROVED || p.getStatus() == ProjectStatus.HIRED) {
                    Choice c = new Choice(p);
                    cmbProject.addItem(c);
                    if (previous != null && previous.project.getId() == p.getId()) {
                        toSelect = c;
                    }
                }
            }
            if (toSelect != null) {
                cmbProject.setSelectedItem(toSelect);
            }
        } finally {
            loading = false;
        }
        loadPitches();
    }

    private Project project() {
        Choice c = (Choice) cmbProject.getSelectedItem();
        return c == null ? null : c.project;
    }

    private void loadPitches() {
        Project p = project();
        rows = p == null ? new ArrayList<>() : pitchService.listPitchesForProject(owner, p.getId());
        List<Object[]> data = new ArrayList<>();
        for (WorkRequest r : rows) {
            data.add(new Object[] {r.getSenderName(), Ui.yesNo(r.isSenderVerified()),
                r.getSenderAverageRating() == null ? "New" : String.format("%.1f / 5", r.getSenderAverageRating()),
                r.getMessage(), r.getLink(), r.getStatus().name()});
        }
        Ui.fill(tblPitches, data);
        lblCount.setText(rows.size() + (rows.size() == 1 ? " pitch" : " pitches"));
        if (p != null && txtAmount.getText().trim().isEmpty()) {
            txtAmount.setText(p.getBudget().toPlainString());
        }
        updateButtons();
    }

    private WorkRequest selected() {
        int i = tblPitches.getSelectedRow();
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    private void updateButtons() {
        Project p = project();
        WorkRequest r = selected();
        boolean open = p != null && p.getStatus() == ProjectStatus.APPROVED;
        boolean pending = r != null && r.getStatus() == RequestStatus.PENDING;
        btnOpenLink.setEnabled(r != null && r.getLink() != null);
        btnReject.setEnabled(open && pending);
        btnHire.setEnabled(open && pending);
        btnReport.setEnabled(r != null);
        txtaPitch.setText(r == null ? "" : r.getMessage() + (r.getLink() == null ? "" : "\n" + r.getLink()));
        txtaPitch.setCaretPosition(0);
        if (p == null) {
            lblHelp.setText("You have no approved projects yet. Post one in My Projects and wait for approval.");
        } else if (!open) {
            lblHelp.setText("This project is already hired. The student answers in their Pitches and Offers.");
        } else {
            lblHelp.setText("Hiring sends a HIRE request to the student and sets the project to HIRED. Other pitches close when the student accepts.");
        }
    }

    private void openLink() {
        WorkRequest r = selected();
        if (r == null || r.getLink() == null) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(r.getLink()));
            } else {
                problem("This computer cannot open links from the app. The link is: " + r.getLink());
            }
        } catch (Exception ex) {
            problem("Could not open the link. It is: " + r.getLink());
        }
    }

    private void reject() {
        WorkRequest r = selected();
        if (r != null && attempt(() -> pitchService.rejectPitch(owner, r.getId()))) {
            refresh();
            success("Rejected the pitch from " + r.getSenderName() + ".");
        }
    }

    private void hire() {
        WorkRequest r = selected();
        if (r == null) {
            return;
        }
        if (attempt(() -> pitchService.hire(owner, r.getId(), txtAmount.getText()))) {
            txtAmount.setText("");
            refresh();
            success("Hire request sent to " + r.getSenderName() + ". The project is now HIRED.");
        }
    }

    private void report() {
        WorkRequest r = selected();
        if (r == null) {
            return;
        }
        ReportDialog dialog = new ReportDialog(window(), owner, r.getSenderId(), r.getSenderName(), "Student");
        dialog.setVisible(true);
        if (dialog.isSent()) {
            success("Thank you. Trust and Safety will review your report about " + r.getSenderName() + ".");
        }
    }
}
