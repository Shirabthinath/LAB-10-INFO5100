package proof.role;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Ecosystem-level admin: manages users and approves projects before students can see them. */
public class PlatformAdminRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.PLATFORM_ADMIN;
    }

    @Override
    public String getWorkAreaTitle() {
        return "Platform Administration";
    }

    @Override
    public List<String> getMenuItems() {
        return Collections.unmodifiableList(Arrays.asList(
                "Manage Users", "Approve Projects"));
    }
}
