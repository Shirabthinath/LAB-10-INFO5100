package proof.service;

import proof.model.User;
import proof.model.WorkRequest;

/** A user who lost verification or was disabled, with the report that explains it (if any). */
public class RestrictedAccount {

    private final User user;
    private final String restriction;
    private final WorkRequest report; // null when an admin disabled the account without a report

    public RestrictedAccount(User user, String restriction, WorkRequest report) {
        this.user = user;
        this.restriction = restriction;
        this.report = report;
    }

    public User getUser() {
        return user;
    }

    /** "Account disabled" or "Verification removed". */
    public String getRestriction() {
        return restriction;
    }

    public WorkRequest getReport() {
        return report;
    }
}
