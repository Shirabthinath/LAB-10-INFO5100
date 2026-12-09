package proof.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import proof.model.User;
import proof.role.RoleType;
import proof.util.PasswordHasher;

/**
 * Data access for the users table. All SQL for users lives here.
 * Every query uses a PreparedStatement, so typed text can never change the SQL (no SQL injection).
 * The methods only run SQL on the connection they are given; the services decide the rules
 * and whether several calls form one transaction.
 */
public class UserDAO {

    private static final String SELECT =
            "SELECT u.id, u.username, u.full_name, u.email, u.role, u.organization_id, "
            + "o.name AS organization_name, u.verified, u.active "
            + "FROM users u LEFT JOIN organizations o ON o.id = u.organization_id ";

    /**
     * Looks for a user with this username AND this password.
     * The typed password is hashed first and compared with the stored hash.
     */
    public Optional<User> authenticate(Connection conn, String username, String plainPassword) throws SQLException {
        String sql = SELECT + "WHERE u.username = ? AND u.password_hash = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, PasswordHasher.sha256(plainPassword));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** All users, ordered by id. */
    public List<User> findAll(Connection conn) throws SQLException {
        return query(conn, SELECT + "ORDER BY u.id");
    }

    public Optional<User> findById(Connection conn, int id) throws SQLException {
        List<User> found = query(conn, SELECT + "WHERE u.id = ?", id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** The first active user with this role, used to pick who receives a new work request. */
    public Optional<User> findFirstActiveByRole(Connection conn, RoleType role) throws SQLException {
        List<User> found = query(conn, SELECT + "WHERE u.role = ? AND u.active = TRUE ORDER BY u.id LIMIT 1", role.name());
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** Students who lost their verification, and every disabled account. */
    public List<User> findRestricted(Connection conn) throws SQLException {
        return query(conn, SELECT
                + "WHERE (u.role = 'STUDENT' AND u.verified = FALSE) OR u.active = FALSE ORDER BY u.id");
    }

    /** Creates a user and returns the new id. {@code passwordHash} is already hashed. */
    public int insert(Connection conn, String username, String passwordHash, String fullName, String email,
                      RoleType role, Integer organizationId, boolean verified) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, full_name, email, role, organization_id, verified) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, fullName);
            ps.setString(4, email);
            ps.setString(5, role.name());
            ps.setObject(6, organizationId);
            ps.setBoolean(7, verified);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public void update(Connection conn, int id, String fullName, String email, RoleType role,
                       Integer organizationId, boolean verified) throws SQLException {
        String sql = "UPDATE users SET full_name = ?, email = ?, role = ?, organization_id = ?, verified = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, role.name());
            ps.setObject(4, organizationId);
            ps.setBoolean(5, verified);
            ps.setInt(6, id);
            ps.executeUpdate();
        }
    }

    public void updatePassword(Connection conn, int id, String passwordHash) throws SQLException {
        execute(conn, "UPDATE users SET password_hash = ? WHERE id = ?", passwordHash, id);
    }

    public void setActive(Connection conn, int id, boolean active) throws SQLException {
        execute(conn, "UPDATE users SET active = ? WHERE id = ?", active, id);
    }

    public void setVerified(Connection conn, int id, boolean verified) throws SQLException {
        execute(conn, "UPDATE users SET verified = ? WHERE id = ?", verified, id);
    }

    /** Deletes the user. Their projects and work requests are deleted with them (ON DELETE CASCADE). */
    public void delete(Connection conn, int id) throws SQLException {
        execute(conn, "DELETE FROM users WHERE id = ?", id);
    }

    public boolean usernameExists(Connection conn, String username) throws SQLException {
        return exists(conn, "SELECT 1 FROM users WHERE username = ?", username);
    }

    /** True when another user (not {@code exceptUserId}) already uses this email. Use 0 for a new user. */
    public boolean emailExists(Connection conn, String email, int exceptUserId) throws SQLException {
        return exists(conn, "SELECT 1 FROM users WHERE email = ? AND id <> ?", email, exceptUserId);
    }

    public int countActiveByRole(Connection conn, RoleType role) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM users WHERE role = ? AND active = TRUE")) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // ---------- helpers ----------

    private List<User> query(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<User> users = new ArrayList<>();
                while (rs.next()) {
                    users.add(map(rs));
                }
                return users;
            }
        }
    }

    private void execute(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }

    private boolean exists(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Turns the current row of the result set into a User object. */
    private User map(ResultSet rs) throws SQLException {
        int orgValue = rs.getInt("organization_id");
        Integer organizationId = rs.wasNull() ? null : orgValue; // NULL for the two admin roles
        return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getString("email"),
                RoleType.fromDatabase(rs.getString("role")),
                organizationId,
                rs.getString("organization_name"),
                rs.getBoolean("verified"),
                rs.getBoolean("active"));
    }
}
