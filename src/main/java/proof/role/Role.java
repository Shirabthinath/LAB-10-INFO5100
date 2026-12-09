package proof.role;

import java.util.List;

/**
 * Base class of the role hierarchy. A Role describes what a kind of user can do.
 * Each subclass supplies its own title and menu, and the work area screen is built
 * from those, so adding a role never means editing the login code.
 */
public abstract class Role {

    public abstract RoleType getType();

    /** Title shown at the top of this role's work area. */
    public abstract String getWorkAreaTitle();

    /** The actions this role can open from its menu. */
    public abstract List<String> getMenuItems();

    public boolean isAdmin() {
        return getType().isAdmin();
    }

    @Override
    public String toString() {
        return getType().getDisplayName();
    }
}
