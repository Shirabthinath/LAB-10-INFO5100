package proof.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import proof.dao.DataAccessException;
import proof.dao.UserDAO;
import proof.dao.WorkRequestDAO;
import proof.db.DatabaseConnector;
import proof.model.RequestStatus;
import proof.model.RequestType;
import proof.model.User;
import proof.model.WorkRequest;
import proof.role.RoleType;

/**
 * Reports about other users. A Business Owner or a Student sends a REPORT to the Trust and Safety Admin
 * (crossing the two enterprises). The admin dismisses it or takes action, and can restore restricted accounts.
 */
public class ReportService {

    /** The reasons offered in the Report dialog. */
    public static final List<String> REASONS =
            Collections.unmodifiableList(Arrays.asList("Spam", "Fake work", "Harassment", "Other"));

    private final DatabaseConnector db;
    private final UserDAO users;
    private final WorkRequestDAO requests;

    public ReportService() {
        this(DatabaseConnector.getInstance(), new UserDAO(), new WorkRequestDAO());
    }

    public ReportService(DatabaseConnector db, UserDAO users, WorkRequestDAO requests) {
        this.db = db;
        this.users = users;
        this.requests = requests;
    }

    // ---------- Owner or Student: send a report ----------

    /**
     * Sends a REPORT about another user. The rules: you cannot report yourself or an admin,
     * and you can report the same person only once.
     */
    public int send(User reporter, int subjectUserId, String reason, String details) {
        Access.require(reporter, RoleType.BUSINESS_OWNER, RoleType.STUDENT);
        if (reason == null || !REASONS.contains(reason)) {
            throw new BusinessRuleException("Please choose a reason.");
        }
        String text = Validation.text(details, "Details", 5, 200);
        if (reporter.getId() == subjectUserId) {
            throw new BusinessRuleException("You cannot report yourself.");
        }
        try {
            return db.transaction("Could not send the report", conn -> {
                User subject = users.findById(conn, subjectUserId)
                        .orElseThrow(() -> new BusinessRuleException("That user no longer exists."));
                if (subject.getRoleType().isAdmin()) {
                    throw new BusinessRuleException("Admin accounts cannot be reported here.");
                }
                User admin = users.findFirstActiveByRole(conn, RoleType.TRUST_SAFETY_ADMIN).orElseThrow(
                        () -> new BusinessRuleException("No Trust and Safety Admin is available right now."));
                if (requests.reportExists(conn, reporter.getId(), subjectUserId)) {
                    throw new BusinessRuleException("You already reported this person. Trust and Safety will review it.");
                }
                WorkRequest report = new WorkRequest();
                report.setType(RequestType.REPORT);
                report.setSenderId(reporter.getId());
                report.setReceiverId(admin.getId());
                report.setSubjectUserId(subjectUserId);
                report.setMessage(reason + " - " + text);
                return requests.insert(conn, report);
            });
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("You already reported this person. Trust and Safety will review it.");
            }
            throw e;
        }
    }

    // ---------- Trust and Safety Admin ----------

    /** The admin's work queue of REPORT requests, newest first. */
    public List<WorkRequest> listReports(User admin) {
        Access.require(admin, RoleType.TRUST_SAFETY_ADMIN);
        return db.read("Could not load the reports",
                conn -> requests.findByReceiver(conn, admin.getId(), RequestType.REPORT));
    }

    /** Which actions make sense for the account named in this report. */
    public List<ReportAction> actionsFor(WorkRequest report) {
        List<ReportAction> actions = new ArrayList<>();
        if (report.getSubjectRole() == RoleType.STUDENT && report.isSubjectVerified()) {
            actions.add(ReportAction.REMOVE_VERIFICATION);
        }
        if (report.isSubjectActive()) {
            actions.add(ReportAction.DISABLE_ACCOUNT);
        }
        return actions;
    }

    /** Acts on the reported account and closes the report as APPROVED. */
    public void takeAction(User admin, int reportId, ReportAction action, String note) {
        Access.require(admin, RoleType.TRUST_SAFETY_ADMIN);
        if (action == null) {
            throw new BusinessRuleException("Please choose an action.");
        }
        String n = Validation.text(note, "Resolution note", 0, 150);
        db.transaction("Could not save the decision", conn -> {
            WorkRequest report = pendingReport(conn, admin, reportId);
            User subject = users.findById(conn, report.getSubjectUserId())
                    .orElseThrow(() -> new BusinessRuleException("The reported user no longer exists."));
            if (action == ReportAction.REMOVE_VERIFICATION) {
                if (subject.getRoleType() != RoleType.STUDENT || !subject.isVerified()) {
                    throw new BusinessRuleException("That account is not a verified student.");
                }
                users.setVerified(conn, subject.getId(), false);
            } else {
                if (subject.getRoleType().isAdmin() || !subject.isActive()) {
                    throw new BusinessRuleException("That account cannot be disabled.");
                }
                users.setActive(conn, subject.getId(), false);
            }
            requests.setStatus(conn, reportId, RequestStatus.APPROVED,
                    action.getResolution() + (n.isEmpty() ? "" : ": " + n));
            return null;
        });
    }

    /** Closes the report as REJECTED without touching the account. */
    public void dismiss(User admin, int reportId, String note) {
        Access.require(admin, RoleType.TRUST_SAFETY_ADMIN);
        String n = Validation.text(note, "Resolution note", 0, 150);
        db.transaction("Could not save the decision", conn -> {
            pendingReport(conn, admin, reportId);
            requests.setStatus(conn, reportId, RequestStatus.REJECTED, "No action" + (n.isEmpty() ? "" : ": " + n));
            return null;
        });
    }

    private WorkRequest pendingReport(java.sql.Connection conn, User admin, int reportId) throws java.sql.SQLException {
        WorkRequest report = requests.findById(conn, reportId, true)
                .orElseThrow(() -> new BusinessRuleException("That report no longer exists."));
        if (report.getType() != RequestType.REPORT || report.getReceiverId() != admin.getId()) {
            throw new BusinessRuleException("That report is not in your queue.");
        }
        if (report.getStatus() != RequestStatus.PENDING) {
            throw new BusinessRuleException("That report was already decided.");
        }
        return report;
    }

    /** Students without verification and disabled accounts, each with the report that explains it. */
    public List<RestrictedAccount> listRestricted(User admin) {
        Access.require(admin, RoleType.TRUST_SAFETY_ADMIN);
        return db.read("Could not load the restricted accounts", conn -> {
            List<RestrictedAccount> list = new ArrayList<>();
            for (User u : users.findRestricted(conn)) {
                String restriction = u.isActive() ? "Verification removed" : "Account disabled";
                WorkRequest report = requests.findLatestApprovedReportAbout(conn, u.getId()).orElse(null);
                list.add(new RestrictedAccount(u, restriction, report));
            }
            return list;
        });
    }

    /** Gives a restricted account its access back: active again, and verified again if it is a student. */
    public void restore(User admin, int userId) {
        Access.require(admin, RoleType.TRUST_SAFETY_ADMIN);
        db.transaction("Could not restore the account", conn -> {
            User u = users.findById(conn, userId)
                    .orElseThrow(() -> new BusinessRuleException("That user no longer exists."));
            users.setActive(conn, userId, true);
            if (u.getRoleType() == RoleType.STUDENT) {
                users.setVerified(conn, userId, true);
            }
            return null;
        });
    }
}
