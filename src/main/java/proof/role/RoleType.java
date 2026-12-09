package proof.role;

/**
 * The four roles in the Proof ecosystem. The names match the users.role ENUM in the database.
 * Two are admin roles, two are normal roles.
 */
public enum RoleType {
    PLATFORM_ADMIN("Platform Admin", true),
    TRUST_SAFETY_ADMIN("Trust and Safety Admin", true),
    BUSINESS_OWNER("Business Owner", false),
    STUDENT("Student", false);

    private final String displayName;
    private final boolean admin;

    RoleType(String displayName, boolean admin) {
        this.displayName = displayName;
        this.admin = admin;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isAdmin() {
        return admin;
    }

    /** Converts the text stored in the database into the enum. */
    public static RoleType fromDatabase(String value) {
        return RoleType.valueOf(value.trim().toUpperCase());
    }
}
