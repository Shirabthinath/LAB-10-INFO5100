package proof.role;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RoleFactoryTest {

    @Test
    public void factoryBuildsTheRightSubclassForEachType() {
        assertTrue(RoleFactory.create(RoleType.PLATFORM_ADMIN) instanceof PlatformAdminRole);
        assertTrue(RoleFactory.create(RoleType.TRUST_SAFETY_ADMIN) instanceof TrustSafetyAdminRole);
        assertTrue(RoleFactory.create(RoleType.BUSINESS_OWNER) instanceof BusinessOwnerRole);
        assertTrue(RoleFactory.create(RoleType.STUDENT) instanceof StudentRole);
    }

    @Test
    public void everyRoleReportsItsOwnType() {
        for (RoleType type : RoleType.values()) {
            assertEquals(type, RoleFactory.create(type).getType());
        }
    }

    @Test
    public void exactlyTwoAdminAndTwoNormalRoles() {
        int admins = 0;
        int normals = 0;
        for (RoleType type : RoleType.values()) {
            if (RoleFactory.create(type).isAdmin()) {
                admins++;
            } else {
                normals++;
            }
        }
        assertEquals(2, admins);
        assertEquals(2, normals);
    }

    @Test
    public void everyRoleHasATitleAndAMenu() {
        for (RoleType type : RoleType.values()) {
            Role role = RoleFactory.create(type);
            assertFalse(role.getWorkAreaTitle().isEmpty());
            assertFalse(role.getMenuItems().isEmpty());
        }
    }

    @Test
    public void menusMatchTheScreensInTheUiDesign() {
        assertEquals(java.util.Arrays.asList("Manage Users", "Approve Projects"),
                RoleFactory.create(RoleType.PLATFORM_ADMIN).getMenuItems());
        assertEquals(java.util.Arrays.asList("Reports", "Restricted Accounts"),
                RoleFactory.create(RoleType.TRUST_SAFETY_ADMIN).getMenuItems());
        assertEquals(java.util.Arrays.asList("My Projects", "Review Pitches", "Complete and Rate"),
                RoleFactory.create(RoleType.BUSINESS_OWNER).getMenuItems());
        assertEquals(java.util.Arrays.asList("Browse Projects", "My Pitches and Offers"),
                RoleFactory.create(RoleType.STUDENT).getMenuItems());
    }

    @Test
    public void databaseTextMapsToTheEnum() {
        assertEquals(RoleType.STUDENT, RoleType.fromDatabase("STUDENT"));
        assertEquals(RoleType.PLATFORM_ADMIN, RoleType.fromDatabase("PLATFORM_ADMIN"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullTypeIsRejected() {
        RoleFactory.create(null);
    }
}
