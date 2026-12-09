package proof.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import proof.model.ProjectStatus;
import proof.model.RequestStatus;
import proof.model.User;
import proof.model.WorkRequest;
import proof.service.ProjectService;

/**
 * Platform Admin: the work queue of POSTING requests. Approving opens a project to students.
 * Also shows a bar chart of projects by status.
 * Variable names follow the build guide (tblProjects, btnApprove, btnReject, pnlChart).
 */
class ApproveProjectsPanel extends Page {

    private static final long serialVersionUID = 1L;

    private final User admin;
    private final ProjectService service = new ProjectService();
    private final JTable tblProjects = Ui.table("Request", "Owner", "Project", "Budget", "Submitted", "Status");
    private final JButton btnApprove = new JButton("Approve");
    private final JButton btnReject = new JButton("Reject");
    private final JLabel lblPending = Ui.hint("");
    private final JLabel lblDetailTitle = Ui.cardTitle("Select a request to read the project");
    private final JTextArea txtaDescription = new JTextArea();
    private final BarChartPanel pnlChart = new BarChartPanel();
    private List<WorkRequest> rows = new ArrayList<>();

    ApproveProjectsPanel(User admin) {
        super("Approve Projects", "Your work queue of POSTING requests. Approving a project lets students see and pitch for it.");
        this.admin = admin;

        Theme.primary(btnApprove);
        Theme.danger(btnReject);
        Ui.widths(tblProjects, 80, 150, 300, 110, 130, 120);
        txtaDescription.setEditable(false);

        JPanel queue = Ui.card(18);
        queue.add(Ui.row(10, btnApprove, btnReject, Ui.spacer(), lblPending), BorderLayout.NORTH);
        queue.add(Ui.scroll(tblProjects), BorderLayout.CENTER);

        JPanel details = Ui.card(18);
        details.add(lblDetailTitle, BorderLayout.NORTH);
        details.add(Ui.textArea(txtaDescription, 90), BorderLayout.CENTER);

        JPanel chart = Ui.card(18);
        chart.add(Ui.cardTitle("Projects by status"), BorderLayout.NORTH);
        chart.add(pnlChart, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(1, 2, 16, 0));
        bottom.setOpaque(false);
        bottom.setPreferredSize(new Dimension(100, 200));
        bottom.add(details);
        bottom.add(chart);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        content.add(queue, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        setContent(content);

        tblProjects.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelected();
            }
        });
        btnApprove.addActionListener(e -> decide(true));
        btnReject.addActionListener(e -> decide(false));
        Theme.apply(this);
        showSelected();
    }

    @Override
    protected void reload() {
        rows = service.listPostings(admin);
        List<Object[]> data = new ArrayList<>();
        int pending = 0;
        for (WorkRequest r : rows) {
            data.add(new Object[] {"#" + r.getId(), r.getSenderName(), r.getProjectTitle(),
                Ui.money(r.getProjectBudget()), Ui.date(r.getCreatedAt()), r.getStatus().name()});
            if (r.getStatus() == RequestStatus.PENDING) {
                pending++;
            }
        }
        Ui.fill(tblProjects, data);
        lblPending.setText(pending + (pending == 1 ? " pending request" : " pending requests"));

        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Map.Entry<ProjectStatus, Integer> e : service.countByStatus().entrySet()) {
            counts.put(e.getKey().name(), e.getValue());
        }
        pnlChart.setValues(counts);
        showSelected();
    }

    private WorkRequest selected() {
        int i = tblProjects.getSelectedRow();
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    private void showSelected() {
        WorkRequest r = selected();
        if (r == null) {
            lblDetailTitle.setText("Select a request to read the project");
            txtaDescription.setText("");
        } else {
            lblDetailTitle.setText(r.getProjectTitle() + "  -  " + Ui.money(r.getProjectBudget()) + "  -  by " + r.getSenderName());
            txtaDescription.setText(r.getProjectDescription());
            txtaDescription.setCaretPosition(0);
        }
        boolean pending = r != null && r.getStatus() == RequestStatus.PENDING;
        btnApprove.setEnabled(pending);
        btnReject.setEnabled(pending);
    }

    private void decide(boolean approve) {
        WorkRequest r = selected();
        if (r == null) {
            return;
        }
        if (attempt(() -> service.decide(admin, r.getId(), approve))) {
            refresh();
            success((approve ? "Approved " : "Rejected ") + "\"" + r.getProjectTitle() + "\".");
        } else {
            refresh();
        }
    }
}
