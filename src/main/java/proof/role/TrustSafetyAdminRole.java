package proof.role;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Proof staff who keep the marketplace safe. Owners and students send them reports about other users;
 * they dismiss a report or act on it (remove a student's verification, or disable an account).
 * Like the Platform Admin, this role belongs to the whole ecosystem, not to one enterprise.
 */
public class TrustSafetyAdminRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.TRUST_SAFETY_ADMIN;
    }

    @Override
    public String getWorkAreaTitle() {
        return "Trust and Safety Desk";
    }

    @Override
    public List<String> getMenuItems() {
        return Collections.unmodifiableList(Arrays.asList(
                "Reports", "Restricted Accounts"));
    }
}
