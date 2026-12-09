package proof.model;

/** Where a project is in its life. Matches projects.status. */
public enum ProjectStatus {
    PENDING, APPROVED, REJECTED, HIRED, COMPLETED;

    /** Converts the text stored in the database into the enum. */
    public static ProjectStatus fromDatabase(String value) {
        return ProjectStatus.valueOf(value.trim().toUpperCase());
    }
}
