package proof.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import proof.db.DatabaseConnector;
import proof.role.RoleType;

/**
 * Integration tests: they log in against the real database loaded from db/init/*.sql.
 * If the database is not running, these tests are skipped instead of failing.
 * Run db/reset_demo.sql first so the demo users are exactly as seeded.
 */
public class AuthServiceTest {

    private static final String DEMO_PASSWORD = "Proof@123";

    private AuthService auth;

    @Before
    public void setUp() {
        Assume.assumeTrue("Database is not running - skipping", DatabaseConnector.getInstance().isAvailable());
        auth = new AuthService();
    }

    @Test
    public void everyDemoUserCanLogInWithTheRightRole() {
        String[][] expected = {
                {"platform_admin", "PLATFORM_ADMIN"},
                {"safety_admin", "TRUST_SAFETY_ADMIN"},
                {"owner_maria", "BUSINESS_OWNER"},
                {"owner_dev", "BUSINESS_OWNER"},
                {"student_ava", "STUDENT"},
                {"student_noah", "STUDENT"},
                {"student_lena", "STUDENT"},
                {"student_omar", "STUDENT"},
        };
        for (String[] row : expected) {
            LoginResult result = auth.login(row[0], DEMO_PASSWORD);
            assertTrue(row[0] + " should log in", result.isSuccess());
            assertEquals(RoleType.valueOf(row[1]), result.getUser().getRoleType());
        }
    }

    @Test
    public void platformAdminHasNoOrganization() {
        LoginResult result = auth.login("platform_admin", DEMO_PASSWORD);
        assertTrue(result.isSuccess());
        assertEquals(null, result.getUser().getOrganizationId());
    }

    @Test
    public void usernameIsTrimmed() {
        assertTrue(auth.login("  owner_maria  ", DEMO_PASSWORD).isSuccess());
    }

    @Test
    public void wrongPasswordIsRejected() {
        LoginResult result = auth.login("owner_maria", "wrong-password");
        assertFalse(result.isSuccess());
        assertEquals("Invalid username or password.", result.getMessage());
    }

    @Test
    public void unknownUserGetsTheSameMessageAsAWrongPassword() {
        LoginResult result = auth.login("nobody", DEMO_PASSWORD);
        assertFalse(result.isSuccess());
        assertEquals("Invalid username or password.", result.getMessage());
    }

    @Test
    public void blankInputIsRejectedBeforeTheDatabaseIsUsed() {
        assertFalse(auth.login("", DEMO_PASSWORD).isSuccess());
        assertFalse(auth.login("   ", DEMO_PASSWORD).isSuccess());
        assertFalse(auth.login(null, DEMO_PASSWORD).isSuccess());
        assertFalse(auth.login("owner_maria", "").isSuccess());
        assertFalse(auth.login("owner_maria", null).isSuccess());
    }

    @Test
    public void sqlInjectionAttemptDoesNotLogIn() {
        assertFalse(auth.login("' OR '1'='1", "' OR '1'='1").isSuccess());
        assertFalse(auth.login("owner_maria' --", DEMO_PASSWORD).isSuccess());
    }

    @Test
    public void unverifiedStudentLogsInWithANotice() {
        LoginResult result = auth.login("student_omar", DEMO_PASSWORD);
        assertTrue(result.isSuccess());
        assertFalse(result.getUser().isVerified());
        assertNotNull(result.getMessage());
        assertFalse(result.getMessage().isEmpty());
    }

    @Test
    public void verifiedStudentGetsNoNotice() {
        LoginResult result = auth.login("student_ava", DEMO_PASSWORD);
        assertTrue(result.isSuccess());
        assertTrue(result.getUser().isVerified());
        assertEquals("", result.getMessage());
    }
}
