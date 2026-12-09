package proof.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import proof.dao.ProjectDAO;
import proof.dao.UserDAO;
import proof.dao.WorkRequestDAO;
import proof.db.DatabaseConnector;
import proof.model.Project;
import proof.model.ProjectStatus;
import proof.model.RequestStatus;
import proof.model.RequestType;
import proof.model.User;
import proof.model.WorkRequest;
import proof.role.RoleType;

/**
 * Projects and their approval. A Business Owner posts a project, which creates a POSTING work request
 * in the Platform Admin's queue. Approving the request opens the project to students.
 */
public class ProjectService {

    private final DatabaseConnector db;
    private final ProjectDAO projects;
    private final WorkRequestDAO requests;
    private final UserDAO users;

    public ProjectService() {
        this(DatabaseConnector.getInstance(), new ProjectDAO(), new WorkRequestDAO(), new UserDAO());
    }

    public ProjectService(DatabaseConnector db, ProjectDAO projects, WorkRequestDAO requests, UserDAO users) {
        this.db = db;
        this.projects = projects;
        this.requests = requests;
        this.users = users;
    }

    // ---------- Business Owner ----------

    /** Creates the project (status PENDING) and sends a POSTING request to the Platform Admin. */
    public Project post(User owner, String title, String description, String budgetText) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        String t = Validation.text(title, "Title", 3, 150);
        String d = Validation.text(description, "Description", 10, 2000);
        BigDecimal budget = Validation.money(budgetText, "Budget");
        return db.transaction("Could not post the project", conn -> {
            User admin = users.findFirstActiveByRole(conn, RoleType.PLATFORM_ADMIN).orElseThrow(
                    () -> new BusinessRuleException("No Platform Admin is available to approve projects right now."));
            int id = projects.insert(conn, owner.getId(), t, d, budget);
            WorkRequest posting = new WorkRequest();
            posting.setType(RequestType.POSTING);
            posting.setSenderId(owner.getId());
            posting.setReceiverId(admin.getId());
            posting.setProjectId(id);
            posting.setMessage("Please approve my project: " + t);
            requests.insert(conn, posting);
            return projects.findById(conn, id, false).get();
        });
    }

    /**
     * Edits a project that is still waiting for approval or was rejected. It goes back to PENDING,
     * so the Platform Admin looks at the new version.
     */
    public void update(User owner, int projectId, String title, String description, String budgetText) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        String t = Validation.text(title, "Title", 3, 150);
        String d = Validation.text(description, "Description", 10, 2000);
        BigDecimal budget = Validation.money(budgetText, "Budget");
        db.transaction("Could not save the project", conn -> {
            Project p = ownedProject(conn, owner, projectId);
            if (p.getStatus() != ProjectStatus.PENDING && p.getStatus() != ProjectStatus.REJECTED) {
                throw new BusinessRuleException(
                        "Only a project that is waiting for approval or was rejected can be edited.");
            }
            projects.update(conn, projectId, t, d, budget, ProjectStatus.PENDING);
            WorkRequest posting = requests.findByProjectAndType(conn, projectId, RequestType.POSTING, true).orElse(null);
            if (posting != null) {
                requests.setStatus(conn, posting.getId(), RequestStatus.PENDING, null);
            }
            return null;
        });
    }

    /** Deletes a project (and its work requests). A project that was hired or completed is kept as a record. */
    public void delete(User owner, int projectId) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        db.transaction("Could not delete the project", conn -> {
            Project p = ownedProject(conn, owner, projectId);
            if (p.getStatus() == ProjectStatus.HIRED || p.getStatus() == ProjectStatus.COMPLETED) {
                throw new BusinessRuleException("A project that was hired or completed cannot be deleted.");
            }
            projects.delete(conn, projectId);
            return null;
        });
    }

    public List<Project> listMine(User owner) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        return db.read("Could not load your projects", conn -> projects.findByOwner(conn, owner.getId()));
    }

    private Project ownedProject(java.sql.Connection conn, User owner, int projectId) throws java.sql.SQLException {
        Project p = projects.findById(conn, projectId, true)
                .orElseThrow(() -> new BusinessRuleException("That project no longer exists."));
        if (p.getOwnerId() != owner.getId()) {
            throw new BusinessRuleException("That is not your project.");
        }
        return p;
    }

    // ---------- Platform Admin ----------

    /** The admin's work queue of POSTING requests, newest first (all statuses, so the table shows history). */
    public List<WorkRequest> listPostings(User admin) {
        Access.require(admin, RoleType.PLATFORM_ADMIN);
        return db.read("Could not load the project requests",
                conn -> requests.findByReceiver(conn, admin.getId(), RequestType.POSTING));
    }

    /** Approve (project opens to students) or reject (project is closed) a pending POSTING request. */
    public void decide(User admin, int requestId, boolean approve) {
        Access.require(admin, RoleType.PLATFORM_ADMIN);
        db.transaction("Could not save the decision", conn -> {
            WorkRequest r = requests.findById(conn, requestId, true)
                    .orElseThrow(() -> new BusinessRuleException("That request no longer exists."));
            if (r.getType() != RequestType.POSTING || r.getReceiverId() != admin.getId()) {
                throw new BusinessRuleException("That request is not in your queue.");
            }
            if (r.getStatus() != RequestStatus.PENDING) {
                throw new BusinessRuleException("That request was already decided.");
            }
            requests.setStatus(conn, requestId, approve ? RequestStatus.APPROVED : RequestStatus.REJECTED, null);
            projects.setStatus(conn, r.getProjectId(), approve ? ProjectStatus.APPROVED : ProjectStatus.REJECTED);
            return null;
        });
    }

    /** How many projects are in each status, for the chart on the Approve Projects screen. */
    public Map<ProjectStatus, Integer> countByStatus() {
        return db.read("Could not count the projects", projects::countByStatus);
    }

    // ---------- Students ----------

    /** Approved projects that students can pitch for. */
    public List<Project> listOpen() {
        return db.read("Could not load the projects", projects::findOpen);
    }
}
