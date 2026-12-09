package proof.model;

import proof.role.Role;
import proof.role.RoleFactory;
import proof.role.RoleType;

/** One row of the users table. The password hash is deliberately not kept here. */
public class User {

    private final int id;
    private final String username;
    private final String fullName;
    private final String email;
    private final RoleType roleType;
    private final Integer organizationId; // null for the two admin roles
    private final boolean verified;
    private final boolean active;
    private final String organizationName; // for display; null when the user has no organization

    public User(int id, String username, String fullName, String email, RoleType roleType,
                Integer organizationId, boolean verified, boolean active) {
        this(id, username, fullName, email, roleType, organizationId, null, verified, active);
    }

    public User(int id, String username, String fullName, String email, RoleType roleType,
                Integer organizationId, String organizationName, boolean verified, boolean active) {
        this.organizationName = organizationName;
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.roleType = roleType;
        this.organizationId = organizationId;
        this.verified = verified;
        this.active = active;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public RoleType getRoleType() {
        return roleType;
    }

    public Integer getOrganizationId() {
        return organizationId;
    }

    /** Name of the user's organization, or null for the two ecosystem-level admins. */
    public String getOrganizationName() {
        return organizationName;
    }

    public boolean isVerified() {
        return verified;
    }

    public boolean isActive() {
        return active;
    }

    /** The Role object for this user, built by the factory. */
    public Role getRole() {
        return RoleFactory.create(roleType);
    }

    @Override
    public String toString() {
        return fullName + " (" + roleType.getDisplayName() + ")";
    }
}
