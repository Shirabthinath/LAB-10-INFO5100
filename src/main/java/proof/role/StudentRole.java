package proof.role;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Student: browses approved projects, sends pitches, answers hire offers. */
public class StudentRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.STUDENT;
    }

    @Override
    public String getWorkAreaTitle() {
        return "Student Workspace";
    }

    @Override
    public List<String> getMenuItems() {
        return Collections.unmodifiableList(Arrays.asList(
                "Browse Projects", "My Pitches and Offers"));
    }
}
