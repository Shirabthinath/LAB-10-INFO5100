package proof.db;

import java.sql.Connection;
import java.sql.SQLException;

/** A piece of database work that runs on one connection. Used with DatabaseConnector.read() and transaction(). */
@FunctionalInterface
public interface SqlWork<T> {
    T run(Connection conn) throws SQLException;
}
