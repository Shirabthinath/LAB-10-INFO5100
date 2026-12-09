package proof.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import proof.dao.UserDAO;
import proof.db.DatabaseConnector;
import proof.model.User;
import proof.role.RoleType;
import proof.util.PasswordHasher;

/**
 * Base class for tests that need the running database (docker compose up -d).
 * They are skipped when it is not running. Every test creates its own users with unique names and
 * deletes them afterwards; the projects and requests of those users are deleted with them
 * (ON DELETE CASCADE), so the demo data is never changed.
 */
public abstract class DatabaseTest {

    protected static final String PASSWORD = "Proof@123";

    protected final DatabaseConnector db = DatabaseConnector.getInstance();
    protected final UserDAO userDao = new UserDAO();
    private final List<Integer> createdUsers = new ArrayList<>();
    private static int counter = 0;

    @Before
    public void requireDatabase() {
        Assume.assumeTrue("Database is not running - skipping", db.isAvailable());
    }

    @After
    public void deleteTestUsers() {
        if (!db.isAvailable()) {
            return;
        }
        for (int id : createdUsers) {
            db.read("cleanup", conn -> {
                userDao.delete(conn, id);
                return null;
            });
        }
        createdUsers.clear();
    }

    /** Creates a user straight in the database (no sign-up rules). */
    protected User newUser(String prefix, RoleType role, boolean verified) {
        String name = prefix + "_" + Long.toString(System.nanoTime() % 100000000L, 36) + (counter++);
        Integer org = role == RoleType.STUDENT ? Integer.valueOf(2) : role == RoleType.BUSINESS_OWNER ? Integer.valueOf(1) : null;
        int id = db.read("create test user", conn -> userDao.insert(conn, name, PasswordHasher.sha256(PASSWORD),
                "Test " + prefix, name + "@test.edu", role, org, verified));
        createdUsers.add(id);
        return reload(id);
    }

    /** Remember a user created by a service (sign-up or admin) so it is deleted after the test. */
    protected User track(User user) {
        createdUsers.add(user.getId());
        return user;
    }

    protected User reload(int id) {
        Optional<User> found = db.read("load user", conn -> userDao.findById(conn, id));
        return found.orElseThrow(() -> new AssertionError("User " + id + " should exist"));
    }

    protected boolean exists(int id) {
        return db.read("load user", conn -> userDao.findById(conn, id)).isPresent();
    }

    protected User seeded(String username) {
        return db.read("load seeded user", conn -> userDao.authenticate(conn, username, PASSWORD))
                .orElseThrow(() -> new AssertionError("Seed user missing: " + username));
    }
}
