package proof.service;

import java.util.Optional;
import proof.dao.DataAccessException;
import proof.dao.UserDAO;
import proof.db.DatabaseConnector;
import proof.model.User;
import proof.role.RoleType;

/**
 * Login rules, kept out of the screen so the screen only shows what this class decides.
 * login() never throws: every problem comes back as a LoginResult with a friendly message.
 */
public class AuthService {

    private final DatabaseConnector db;
    private final UserDAO userDAO;

    public AuthService() {
        this(DatabaseConnector.getInstance(), new UserDAO());
    }

    public AuthService(DatabaseConnector db, UserDAO userDAO) {
        this.db = db;
        this.userDAO = userDAO;
    }

    public LoginResult login(String username, String password) {
        // 1. Check the input before touching the database.
        String name = username == null ? "" : username.trim();
        if (name.isEmpty()) {
            return LoginResult.failure("Please enter your username.");
        }
        if (password == null || password.isEmpty()) {
            return LoginResult.failure("Please enter your password.");
        }

        try {
            // 2. Ask the database. The same message is used for "no such user" and "wrong password",
            //    so the screen never reveals which usernames exist.
            Optional<User> found = db.read("Could not check the login",
                    conn -> userDAO.authenticate(conn, name, password));
            if (!found.isPresent()) {
                return LoginResult.failure("Invalid username or password.");
            }

            User user = found.get();

            // 3. Business rules after a correct password.
            if (!user.isActive()) {
                return LoginResult.failure("This account has been disabled. Please contact the Platform Admin.");
            }
            if (user.getRoleType() == RoleType.STUDENT && !user.isVerified()) {
                return LoginResult.success(user,
                        "Your student verification was removed by Trust and Safety. You can browse projects, but you cannot send pitches until it is restored.");
            }
            return LoginResult.success(user, "");

        } catch (DataAccessException e) {
            return LoginResult.failure("Cannot reach the database. Is Docker running?");
        }
    }
}
