package proof.role;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Small business owner: posts problems, reviews pitches, hires a student and rates the result. */
public class BusinessOwnerRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.BUSINESS_OWNER;
    }

    @Override
    public String getWorkAreaTitle() {
        return "Business Owner Workspace";
    }

    @Override
    public List<String> getMenuItems() {
        return Collections.unmodifiableList(Arrays.asList(
                "My Projects", "Review Pitches", "Complete and Rate"));
    }
}
