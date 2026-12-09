package proof.dao;

/**
 * Thrown when a database call fails. It wraps the SQLException so the screens never have to
 * deal with raw JDBC errors; they catch this and show a message instead.
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * True when the database refused the change because of a constraint (duplicate key, foreign key,
     * CHECK). SQL state codes starting with "23" mean "integrity constraint violation".
     */
    public boolean isConstraintViolation() {
        Throwable t = getCause();
        while (t != null) {
            if (t instanceof java.sql.SQLException) {
                String state = ((java.sql.SQLException) t).getSQLState();
                if (state != null && state.startsWith("23")) {
                    return true;
                }
            }
            t = t.getCause();
        }
        return false;
    }
}
