package proof.service;

import java.util.List;
import proof.dao.DataAccessException;
import proof.dao.OrganizationDAO;
import proof.dao.UserDAO;
import proof.db.DatabaseConnector;
import proof.model.Organization;
import proof.model.User;
import proof.role.RoleType;
import proof.util.CollegeEmail;
import proof.util.PasswordHasher;

/**
 * Account rules: public sign-up (Student or Business Owner) and the Platform Admin's
 * create, read, update, disable and delete of every account.
 */
public class UserService {

    private final DatabaseConnector db;
    private final UserDAO users;
    private final OrganizationDAO organizations;

    public UserService() {
        this(DatabaseConnector.getInstance(), new UserDAO(), new OrganizationDAO());
    }

    public UserService(DatabaseConnector db, UserDAO users, OrganizationDAO organizations) {
        this.db = db;
        this.users = users;
        this.organizations = organizations;
    }

    public List<User> listAll() {
        return db.read("Could not load the users", users::findAll);
    }

    /**
     * Public sign-up. A student must use a college email; passing that check verifies the student at once.
     * Business owners need no verification.
     */
    public User register(String fullName, String email, String username, String password, String confirm,
                         RoleType role) {
        if (role != RoleType.STUDENT && role != RoleType.BUSINESS_OWNER) {
            throw new BusinessRuleException("You can sign up as a Student or as a Business Owner.");
        }
        Validation.password(password, confirm);
        return create(fullName, email, username, password, role, true);
    }

    /** The Platform Admin's "Add User" (any of the four roles). */
    public User createByAdmin(User actor, String fullName, String email, String username, String password,
                              RoleType role, boolean verified) {
        Access.require(actor, RoleType.PLATFORM_ADMIN);
        Validation.password(password, null);
        return create(fullName, email, username, password, role, verified);
    }

    private User create(String fullName, String email, String username, String password, RoleType role,
                        boolean verified) {
        String name = Validation.fullName(fullName);
        String mail = Validation.email(email);
        String login = Validation.username(username);
        if (role == RoleType.STUDENT && verified && !CollegeEmail.isCollegeEmail(mail)) {
            throw new BusinessRuleException(
                    "Students need a college email address, for example name@university.edu.");
        }
        try {
            return db.transaction("Could not create the account", conn -> {
                if (users.usernameExists(conn, login)) {
                    throw new BusinessRuleException("That username is already taken. Please choose another.");
                }
                if (users.emailExists(conn, mail, 0)) {
                    throw new BusinessRuleException("An account with that email already exists.");
                }
                int id = users.insert(conn, login, PasswordHasher.sha256(password), name, mail, role,
                        organizationFor(conn, role), verified);
                return users.findById(conn, id).get();
            });
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("That username or email is already in use.");
            }
            throw e;
        }
    }

    /**
     * The Platform Admin's "Edit User". The username cannot change. A blank {@code newPassword} keeps the old one.
     */
    public User update(User actor, int userId, String fullName, String email, RoleType role, boolean verified,
                       String newPassword) {
        Access.require(actor, RoleType.PLATFORM_ADMIN);
        String name = Validation.fullName(fullName);
        String mail = Validation.email(email);
        boolean changePassword = newPassword != null && !newPassword.isEmpty();
        if (changePassword) {
            Validation.password(newPassword, null);
        }
        try {
            return db.transaction("Could not save the user", conn -> {
                User existing = users.findById(conn, userId)
                        .orElseThrow(() -> new BusinessRuleException("That user no longer exists."));
                if (role != existing.getRoleType()) {
                    if (existing.getId() == actor.getId()) {
                        throw new BusinessRuleException("You cannot change your own role.");
                    }
                    requireAnotherActiveAdmin(conn, existing, "change the role of");
                }
                if (users.emailExists(conn, mail, userId)) {
                    throw new BusinessRuleException("Another account already uses that email.");
                }
                users.update(conn, userId, name, mail, role, organizationFor(conn, role), verified);
                if (changePassword) {
                    users.updatePassword(conn, userId, PasswordHasher.sha256(newPassword));
                }
                return users.findById(conn, userId).get();
            });
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("Another account already uses that email.");
            }
            throw e;
        }
    }

    /** Disable or enable an account. A disabled account cannot log in. */
    public void setActive(User actor, int userId, boolean active) {
        Access.require(actor, RoleType.PLATFORM_ADMIN);
        if (!active && actor.getId() == userId) {
            throw new BusinessRuleException("You cannot disable your own account.");
        }
        db.transaction("Could not change the account", conn -> {
            User target = users.findById(conn, userId)
                    .orElseThrow(() -> new BusinessRuleException("That user no longer exists."));
            if (!active) {
                requireAnotherActiveAdmin(conn, target, "disable");
            }
            users.setActive(conn, userId, active);
            return null;
        });
    }

    /** Permanently deletes the account, together with their projects and work requests. */
    public void delete(User actor, int userId) {
        Access.require(actor, RoleType.PLATFORM_ADMIN);
        if (actor.getId() == userId) {
            throw new BusinessRuleException("You cannot delete your own account.");
        }
        db.transaction("Could not delete the user", conn -> {
            User target = users.findById(conn, userId)
                    .orElseThrow(() -> new BusinessRuleException("That user no longer exists."));
            requireAnotherActiveAdmin(conn, target, "delete");
            users.delete(conn, userId);
            return null;
        });
    }

    /** The ecosystem keeps working only while at least one active admin of each kind is left. */
    private void requireAnotherActiveAdmin(java.sql.Connection conn, User target, String verb)
            throws java.sql.SQLException {
        if (target.getRoleType().isAdmin() && target.isActive()
                && users.countActiveByRole(conn, target.getRoleType()) <= 1) {
            throw new BusinessRuleException("You cannot " + verb + " the only active "
                    + target.getRoleType().getDisplayName() + ". Add another one first.");
        }
    }

    /** Students belong to the Campus Talent Network, owners to the Small Business Network, admins to neither. */
    private Integer organizationFor(java.sql.Connection conn, RoleType role) throws java.sql.SQLException {
        String enterpriseType;
        if (role == RoleType.STUDENT) {
            enterpriseType = "CAMPUS";
        } else if (role == RoleType.BUSINESS_OWNER) {
            enterpriseType = "BUSINESS";
        } else {
            return null;
        }
        return organizations.findFirstByEnterpriseType(conn, enterpriseType).map(Organization::getId).orElse(null);
    }
}
