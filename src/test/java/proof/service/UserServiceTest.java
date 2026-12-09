package proof.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;
import proof.dao.DataAccessException;
import proof.model.User;
import proof.role.RoleType;
import proof.util.PasswordHasher;

public class UserServiceTest extends DatabaseTest {

    private final UserService service = new UserService();

    private String unique(String prefix) {
        return prefix + Long.toString(System.nanoTime() % 1000000000L, 36);
    }

    private static void assertRejected(Runnable action, String messagePart) {
        try {
            action.run();
            fail("Expected a BusinessRuleException containing: " + messagePart);
        } catch (BusinessRuleException e) {
            assertTrue("Message was: " + e.getMessage(), e.getMessage().contains(messagePart));
        }
    }

    @Test
    public void studentWithCollegeEmailIsVerifiedAndPlacedInTheCampusOrganization() {
        String name = unique("stu");
        User u = track(service.register("Test Student", name + "@northeastern.edu", name, PASSWORD, PASSWORD, RoleType.STUDENT));
        assertEquals(RoleType.STUDENT, u.getRoleType());
        assertTrue(u.isVerified());
        assertTrue(u.isActive());
        assertEquals("Student Developers", u.getOrganizationName());
    }

    @Test
    public void businessOwnerIsPlacedInTheBusinessOrganization() {
        String name = unique("own");
        User u = track(service.register("Test Owner", name + "@gmail.com", name, PASSWORD, PASSWORD, RoleType.BUSINESS_OWNER));
        assertEquals("Local Business Owners", u.getOrganizationName());
    }

    @Test
    public void studentWithEverydayEmailIsRejected() {
        String name = unique("stu");
        assertRejected(() -> service.register("Test Student", name + "@gmail.com", name, PASSWORD, PASSWORD, RoleType.STUDENT),
                "college email");
    }

    @Test
    public void signUpCannotCreateAnAdmin() {
        String name = unique("adm");
        assertRejected(() -> service.register("Sneaky", name + "@campus.edu", name, PASSWORD, PASSWORD, RoleType.PLATFORM_ADMIN),
                "Student or as a Business Owner");
        assertRejected(() -> service.register("Sneaky", name + "@campus.edu", name, PASSWORD, PASSWORD, RoleType.TRUST_SAFETY_ADMIN),
                "Student or as a Business Owner");
    }

    @Test
    public void duplicateUsernameAndEmailAreRejectedWithFriendlyMessages() {
        String name = unique("dup");
        track(service.register("First", name + "@campus.edu", name, PASSWORD, PASSWORD, RoleType.STUDENT));
        assertRejected(() -> service.register("Second", unique("other") + "@campus.edu", name, PASSWORD, PASSWORD, RoleType.STUDENT),
                "already taken");
        assertRejected(() -> service.register("Second", name + "@campus.edu", unique("other"), PASSWORD, PASSWORD, RoleType.STUDENT),
                "email already exists");
    }

    @Test
    public void badPasswordIsRejectedBeforeAnythingIsSaved() {
        String name = unique("pw");
        assertRejected(() -> service.register("Test", name + "@campus.edu", name, "short", "short", RoleType.STUDENT), "at least 8");
        assertRejected(() -> service.register("Test", name + "@campus.edu", name, PASSWORD, "different1", RoleType.STUDENT), "do not match");
        assertFalse(db.read("check", conn -> userDao.usernameExists(conn, name)));
    }

    @Test
    public void passwordIsStoredAsAHashAndWorksForLogin() {
        String name = unique("login");
        track(service.register("Test", name + "@campus.edu", name, PASSWORD, PASSWORD, RoleType.STUDENT));
        assertTrue(new AuthService().login(name, PASSWORD).isSuccess());
        String stored = db.read("hash", conn -> {
            try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT password_hash FROM users WHERE username = ?")) {
                ps.setString(1, name);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getString(1);
                }
            }
        });
        assertEquals(PasswordHasher.sha256(PASSWORD), stored);
        assertFalse(stored.contains(PASSWORD));
    }

    @Test
    public void platformAdminCanCreateEditDisableAndDelete() {
        User admin = seeded("platform_admin");
        String name = unique("crud");

        // Create
        User created = track(service.createByAdmin(admin, "Crud Person", name + "@example.com", name, PASSWORD,
                RoleType.BUSINESS_OWNER, true));
        assertNotNull(created);
        assertTrue(service.listAll().stream().anyMatch(u -> u.getId() == created.getId()));

        // Update (name, email, role to Student, new password)
        User edited = service.update(admin, created.getId(), "Crud Renamed", name + "@campus.edu", RoleType.STUDENT, false, "NewPass123");
        assertEquals("Crud Renamed", edited.getFullName());
        assertEquals(RoleType.STUDENT, edited.getRoleType());
        assertFalse(edited.isVerified());
        assertEquals("Student Developers", edited.getOrganizationName());
        assertTrue(new AuthService().login(name, "NewPass123").isSuccess());

        // Disable and enable
        service.setActive(admin, created.getId(), false);
        assertFalse(new AuthService().login(name, "NewPass123").isSuccess());
        service.setActive(admin, created.getId(), true);
        assertTrue(new AuthService().login(name, "NewPass123").isSuccess());

        // Delete
        service.delete(admin, created.getId());
        assertFalse(exists(created.getId()));
    }

    @Test
    public void blankPasswordOnEditKeepsTheOldPassword() {
        User admin = seeded("platform_admin");
        User u = newUser("keep", RoleType.BUSINESS_OWNER, true);
        service.update(admin, u.getId(), "Keep Name", u.getEmail(), RoleType.BUSINESS_OWNER, true, "");
        assertTrue(new AuthService().login(u.getUsername(), PASSWORD).isSuccess());
    }

    @Test
    public void adminCannotDisableOrDeleteOrDemoteThemselves() {
        User admin = seeded("platform_admin");
        assertRejected(() -> service.setActive(admin, admin.getId(), false), "your own account");
        assertRejected(() -> service.delete(admin, admin.getId()), "your own account");
        assertRejected(() -> service.update(admin, admin.getId(), admin.getFullName(), admin.getEmail(),
                RoleType.STUDENT, true, ""), "your own role");
    }

    @Test
    public void theOnlyActiveAdminOfAKindCannotBeRemoved() {
        User admin = seeded("platform_admin");
        User safety = seeded("safety_admin");
        assertRejected(() -> service.setActive(admin, safety.getId(), false), "only active Trust and Safety Admin");
        assertRejected(() -> service.delete(admin, safety.getId()), "only active Trust and Safety Admin");
        assertRejected(() -> service.update(admin, safety.getId(), safety.getFullName(), safety.getEmail(),
                RoleType.STUDENT, true, ""), "only active Trust and Safety Admin");
        assertTrue(reload(safety.getId()).isActive());
    }

    @Test
    public void everyoneExceptThePlatformAdminIsRefused() {
        User owner = newUser("own", RoleType.BUSINESS_OWNER, true);
        User student = newUser("stu", RoleType.STUDENT, true);
        String name = unique("evil");
        for (User actor : new User[] {owner, student, seeded("safety_admin")}) {
            assertRejected(() -> service.createByAdmin(actor, "X Person", name + "@x.com", name, PASSWORD,
                    RoleType.PLATFORM_ADMIN, true), "not allowed");
            assertRejected(() -> service.setActive(actor, owner.getId(), false), "not allowed");
            assertRejected(() -> service.delete(actor, owner.getId()), "not allowed");
        }
    }

    @Test
    public void aFailedTransactionIsRolledBack() {
        String name = unique("rollback");
        try {
            db.transaction("test", conn -> {
                userDao.insert(conn, name, PasswordHasher.sha256(PASSWORD), "Rollback", name + "@x.com",
                        RoleType.STUDENT, 2, true);
                throw new IllegalStateException("something went wrong after the insert");
            });
            fail("The exception should have been passed on");
        } catch (IllegalStateException expected) {
            // the insert above must have been undone
        }
        assertFalse(db.read("check", conn -> userDao.usernameExists(conn, name)));
    }

    @Test
    public void databaseConstraintViolationIsRecognised() {
        User u = newUser("dupkey", RoleType.STUDENT, true);
        try {
            db.read("dup", conn -> userDao.insert(conn, u.getUsername(), "x", "Dup", "other@test.edu", RoleType.STUDENT, 2, true));
            fail("The unique key on username should have refused this");
        } catch (DataAccessException e) {
            assertTrue(e.isConstraintViolation());
        }
    }
}
