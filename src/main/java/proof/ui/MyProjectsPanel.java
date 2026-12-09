package proof.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import proof.model.Project;
import proof.model.ProjectStatus;
import proof.model.User;
import proof.service.ProjectService;

/**
 * Business Owner: describe a problem, post it for approval, and manage your projects.
 * Posting sends a POSTING work request to the Platform Admin.
 * Variable names follow the build guide (txtTitle, txtaDescription, txtBudget, btnPost, tblMyProjects, btnEdit, btnDelete).
 */
class MyProjectsPanel extends Page {

    private static final long serialVersionUID = 1L;

    private final User owner;
    private final ProjectService service = new ProjectService();
    private final JTextField txtTitle = new JTextField();
    private final JTextField txtBudget = new JTextField(9);
    private final JTextArea txtaDescription = new JTextArea();
    private final JButton btnPost = new JButton("Post for approval");
    private final JButton btnEdit = new JButton("Save changes");
    private final JButton btnDelete = new JButton("Delete");
    private final JButton btnClear = new JButton("Clear form");
    private final JTable tblMyProjects = Ui.table("ID", "Title", "Budget", "Pitches", "Status");
    private final JLabel lblMode = Ui.hint("");
    private List<Project> rows = new ArrayList<>();

    MyProjectsPanel(User owner) {
        super("My Projects", "Describe a problem, post it for approval, and manage your projects.");
        this.owner = owner;

        Theme.primary(btnPost);
        Theme.secondary(btnEdit);
        Theme.danger(btnDelete);
        Theme.secondary(btnClear);
        Ui.widths(tblMyProjects, 60, 420, 120, 80, 130);

        JPanel form = Ui.card(18);
        JPanel fields = Ui.column(10,
                Ui.row(14, Ui.flex(Ui.labeled("Title", txtTitle)), Ui.labeled("Budget (CAD)", txtBudget)),
                Ui.labeled("What do you need? Describe the problem", Ui.textArea(txtaDescription, 66)),
                Ui.row(10, btnPost, btnEdit, btnDelete, btnClear, Ui.spacer(), lblMode));
        form.add(fields, BorderLayout.CENTER);

        JPanel list = Ui.card(18);
        list.add(Ui.cardTitle("Your projects"), BorderLayout.NORTH);
        list.add(Ui.scroll(tblMyProjects), BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        content.add(form, BorderLayout.NORTH);
        content.add(list, BorderLayout.CENTER);
        setContent(content);

        tblMyProjects.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSelect();
            }
        });
        btnPost.addActionListener(e -> post());
        btnEdit.addActionListener(e -> save());
        btnDelete.addActionListener(e -> delete());
        btnClear.addActionListener(e -> clearForm());
        Theme.apply(this);
        updateButtons();
    }

    @Override
    protected void reload() {
        rows = service.listMine(owner);
        List<Object[]> data = new ArrayList<>();
        for (Project p : rows) {
            data.add(new Object[] {p.getId(), p.getTitle(), Ui.money(p.getBudget()), p.getPitchCount(), p.getStatus().name()});
        }
        Ui.fill(tblMyProjects, data);
        updateButtons();
    }

    private Project selected() {
        int i = tblMyProjects.getSelectedRow();
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    private void onSelect() {
        Project p = selected();
        if (p != null) {
            txtTitle.setText(p.getTitle());
            txtBudget.setText(p.getBudget().toPlainString());
            txtaDescription.setText(p.getDescription());
            txtaDescription.setCaretPosition(0);
        }
        updateButtons();
    }

    private void updateButtons() {
        Project p = selected();
        boolean editable = p != null && (p.getStatus() == ProjectStatus.PENDING || p.getStatus() == ProjectStatus.REJECTED);
        boolean deletable = p != null && p.getStatus() != ProjectStatus.HIRED && p.getStatus() != ProjectStatus.COMPLETED;
        btnPost.setEnabled(p == null);
        btnEdit.setEnabled(editable);
        btnDelete.setEnabled(deletable);
        if (p == null) {
            lblMode.setText("New project");
        } else if (editable) {
            lblMode.setText("Editing project #" + p.getId() + " (it goes back to the approval queue)");
        } else {
            lblMode.setText("Project #" + p.getId() + " is " + p.getStatus().name().toLowerCase() + " and cannot be edited");
        }
    }

    private void clearForm() {
        tblMyProjects.clearSelection();
        txtTitle.setText("");
        txtBudget.setText("");
        txtaDescription.setText("");
        clearBanner();
        updateButtons();
    }

    private void post() {
        if (attempt(() -> service.post(owner, txtTitle.getText(), txtaDescription.getText(), txtBudget.getText()))) {
            String title = txtTitle.getText().trim();
            clearForm();
            refresh();
            success("\"" + title + "\" was posted. The Platform Admin will review it before students can see it.");
        }
    }

    private void save() {
        Project p = selected();
        if (p == null) {
            return;
        }
        if (attempt(() -> service.update(owner, p.getId(), txtTitle.getText(), txtaDescription.getText(), txtBudget.getText()))) {
            refresh();
            success("Saved. \"" + txtTitle.getText().trim() + "\" is back in the approval queue.");
        }
    }

    private void delete() {
        Project p = selected();
        if (p == null) {
            return;
        }
        boolean yes = Dialogs.confirm(window(), "Delete project",
                "Delete \"" + p.getTitle() + "\"? Pitches for it are deleted too. This cannot be undone.", "Delete", true);
        if (yes && attempt(() -> service.delete(owner, p.getId()))) {
            clearForm();
            refresh();
            success("Deleted \"" + p.getTitle() + "\".");
        }
    }
}
