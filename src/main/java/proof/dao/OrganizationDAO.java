package proof.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import proof.model.Organization;

/** Data access for organizations. A new user is placed in the first organization of the matching enterprise. */
public class OrganizationDAO {

    /** @param enterpriseType "BUSINESS" or "CAMPUS", the enterprises.type value */
    public Optional<Organization> findFirstByEnterpriseType(Connection conn, String enterpriseType) throws SQLException {
        String sql = "SELECT o.id, o.name FROM organizations o JOIN enterprises e ON e.id = o.enterprise_id "
                + "WHERE e.type = ? ORDER BY o.id LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, enterpriseType);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(new Organization(rs.getInt("id"), rs.getString("name"))) : Optional.empty();
            }
        }
    }
}
