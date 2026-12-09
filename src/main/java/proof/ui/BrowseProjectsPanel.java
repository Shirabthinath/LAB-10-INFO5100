package proof.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import proof.model.Project;
import proof.model.RequestStatus;
import proof.model.User;
import proof.model.WorkRequest;
import proof.service.PitchService;
import proof.service.ProjectService;

/**
 * Student: find a real problem from the Small Business Network and send a pitch with a link to your work.
 * Variable names follow the build guide (tblOpenProjects, txtaMessage, txtLink, btnSendPitch).
 */
class BrowseProjectsPanel extends Page {

    private static final long serialVersionUID = 1L;

    private final User student;
    private final ProjectService projectService = new ProjectService();
    private final PitchService pitchService = new PitchService();
    private final JTable tblOpenProjects = Ui.table("Title", "Owner", "Budget", "Pitches", "Status");
    private final JTextArea txtaDescription = new JTextArea();
    private final JTextArea txtaMessage = new JTextArea();
    private final JTextField txtLink = new JTextField();
    private final JButton btnSendPitch = new JButton("Send pitch");
    private final JButton btnReport = new JButton("Report owner");
    private final JLabel lblCount = Ui.hint("");
    private final JLabel lblHelp = Ui.hint("");
    private List<Project> rows = new ArrayList<>();
    private Map<Integer, RequestStatus> myPitches = new HashMap<>();

    BrowseProjectsPanel(User student) {
        super("Browse Projects", "Approved projects from the Small Business Network. Pitch with a deck or prototype link.");
        this.student = student;

        Theme.primary(btnSendPitch);
        Theme.secondary(btnReport);
        Ui.widths(tblOpenProjects, 360, 160, 120, 80, 120);
        txtaDescription.setEditable(false);

        JPanel list = Ui.card(18);
        list.add(Ui.row(10, Ui.cardTitle("Open projects"), Ui.spacer(), lblCount), BorderLayout.NORTH);
        list.add(Ui.scroll(tblOpenProjects), BorderLayout.CENTER);

        JPanel left = Ui.column(10,
                Ui.labeled("About this project", Ui.textArea(txtaDescription, 52)),
                Ui.labeled("Your pitch message", Ui.textArea(txtaMessage, 64)));
        JPanel rightInner = Ui.column(10,
                Ui.labeled("Link to deck or prototype", txtLink),
                Ui.row(10, btnSendPitch, btnReport),
                lblHelp);
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.setPreferredSize(new Dimension(340, 10));
        right.add(rightInner, BorderLayout.NORTH);
        JPanel pitch = Ui.card(18);
        pitch.add(Ui.cardTitle("Send a pitch"), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setOpaque(false);
        body.add(left, BorderLayout.CENTER);
        body.add(right, BorderLayout.EAST);
        pitch.add(body, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        content.add(list, BorderLayout.CENTER);
        content.add(pitch, BorderLayout.SOUTH);
        setContent(content);

        tblOpenProjects.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });
        btnSendPitch.addActionListener(e -> send());
        btnReport.addActionListener(e -> report());
        Theme.apply(this);
        showSelected();
    }

    @Override
    protected void reload() {
        rows = projectService.listOpen();
        myPitches = new HashMap<>();
        for (WorkRequest r : pitchService.listMyPitches(student)) {
            myPitches.put(r.getProjectId(), r.getStatus());
        }
        List<Object[]> data = new ArrayList<>();
        for (Project p : rows) {
            RequestStatus mine = myPitches.get(p.getId());
            data.add(new Object[] {p.getTitle(), p.getOwnerName(), Ui.money(p.getBudget()), p.getPitchCount(),
                mine == null ? "OPEN" : mine.name()});
        }
        Ui.fill(tblOpenProjects, data);
        lblCount.setText(rows.size() + (rows.size() == 1 ? " project" : " projects"));
        showSelected();
    }

    private Project selected() {
        int i = tblOpenProjects.getSelectedRow();
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    private void showSelected() {
        Project p = selected();
        txtaDescription.setText(p == null ? "" : p.getDescription());
        txtaDescription.setCaretPosition(0);
        boolean already = p != null && myPitches.containsKey(p.getId());
        btnSendPitch.setEnabled(p != null && !already && student.isVerified());
        btnReport.setEnabled(p != null);
        if (!student.isVerified()) {
            help("Pitching is off until Trust and Safety restores you.");
        } else if (p == null) {
            help("Select a project above to pitch for it.");
        } else if (already) {
            help("You already pitched here. See My Pitches and Offers.");
        } else {
            help("One pitch per project. The owner sees your link.");
        }
    }

    private void help(String text) {
        Theme.wrap(lblHelp, text, 330);
    }

    private void send() {
        Project p = selected();
        if (p == null) {
            return;
        }
        if (attempt(() -> pitchService.sendPitch(student, p.getId(), txtaMessage.getText(), txtLink.getText()))) {
            txtaMessage.setText("");
            txtLink.setText("");
            refresh();
            success("Pitch sent to " + p.getOwnerName() + " for \"" + p.getTitle() + "\".");
        } else {
            refresh();
        }
    }

    private void report() {
        Project p = selected();
        if (p == null) {
            return;
        }
        ReportDialog dialog = new ReportDialog(window(), student, p.getOwnerId(), p.getOwnerName(), "Business Owner");
        dialog.setVisible(true);
        if (dialog.isSent()) {
            success("Thank you. Trust and Safety will review your report about " + p.getOwnerName() + ".");
        }
    }
}
