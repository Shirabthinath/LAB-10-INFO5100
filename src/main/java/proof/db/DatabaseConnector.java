package proof.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import proof.dao.DataAccessException;

/**
 * Singleton that knows how to reach the Proof database.
 *
 * Why a singleton: the connection settings live in exactly one place, and every DAO
 * asks the same object for a connection (the Singleton pattern from Assignment 4).
 *
 * Defaults match docker-compose.yml (MySQL on localhost:3307). They can be overridden
 * with environment variables PROOF_DB_HOST, PROOF_DB_PORT, PROOF_DB_NAME,
 * PROOF_DB_USER and PROOF_DB_PASSWORD, which is how the tests run on another machine.
 */
public final class DatabaseConnector {

    private static final DatabaseConnector INSTANCE = new DatabaseConnector();

    private final String url;
    private final String user;
    private final String password;

    private DatabaseConnector() {
        String host = env("PROOF_DB_HOST", "localhost");
        String port = env("PROOF_DB_PORT", "3307");
        String name = env("PROOF_DB_NAME", "proof_db");
        this.user = env("PROOF_DB_USER", "root");
        this.password = env("PROOF_DB_PASSWORD", "proofroot");
        // useSSL=false + allowPublicKeyRetrieval=true lets the app log in to the Docker MySQL 8 container.
        this.url = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    public static DatabaseConnector getInstance() {
        return INSTANCE;
    }

    /** Opens a new connection. Callers close it with try-with-resources. */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** True when the database answers. Used by the login screen to show a friendly message. */
    public boolean isAvailable() {
        try (Connection c = getConnection()) {
            return c.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Runs read-only (or single-statement) work on a fresh connection and closes it afterwards.
     * A SQLException becomes a DataAccessException, so the screens never see raw JDBC errors.
     */
    public <T> T read(String errorMessage, SqlWork<T> work) {
        try (Connection conn = getConnection()) {
            return work.run(conn);
        } catch (SQLException e) {
            throw new DataAccessException(errorMessage, e);
        }
    }

    /**
     * Runs several statements as ONE transaction: all of them are saved together, or none are.
     * If the work throws anything, the transaction is rolled back and the exception is passed on.
     */
    public <T> T transaction(String errorMessage, SqlWork<T> work) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(errorMessage, e);
        }
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isEmpty()) ? fallback : value;
    }
}
