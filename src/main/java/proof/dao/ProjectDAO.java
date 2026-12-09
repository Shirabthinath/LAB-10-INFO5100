package proof.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import proof.model.Project;
import proof.model.ProjectStatus;

/** Data access for the projects table. */
public class ProjectDAO {

    private static final String SELECT =
            "SELECT p.id, p.title, p.description, p.budget, p.owner_id, u.full_name AS owner_name, "
            + "p.status, p.created_at, "
            + "(SELECT COUNT(*) FROM work_requests w WHERE w.project_id = p.id AND w.type = 'PITCH') AS pitch_count "
            + "FROM projects p JOIN users u ON u.id = p.owner_id ";

    /** Creates a project in status PENDING and returns the new id. */
    public int insert(Connection conn, int ownerId, String title, String description, BigDecimal budget) throws SQLException {
        String sql = "INSERT INTO projects (title, description, budget, owner_id, status) VALUES (?, ?, ?, ?, 'PENDING')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, description);
            ps.setBigDecimal(3, budget);
            ps.setInt(4, ownerId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** @param lock true to lock the row until the transaction ends (FOR UPDATE), so two people cannot change it at once */
    public Optional<Project> findById(Connection conn, int id, boolean lock) throws SQLException {
        List<Project> found = query(conn, SELECT + "WHERE p.id = ?" + (lock ? " FOR UPDATE" : ""), id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    public List<Project> findByOwner(Connection conn, int ownerId) throws SQLException {
        return query(conn, SELECT + "WHERE p.owner_id = ? ORDER BY p.id DESC", ownerId);
    }

    /** Approved projects that students can pitch for. */
    public List<Project> findOpen(Connection conn) throws SQLException {
        return query(conn, SELECT + "WHERE p.status = 'APPROVED' ORDER BY p.id");
    }

    public void update(Connection conn, int id, String title, String description, BigDecimal budget,
                       ProjectStatus status) throws SQLException {
        String sql = "UPDATE projects SET title = ?, description = ?, budget = ?, status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, description);
            ps.setBigDecimal(3, budget);
            ps.setString(4, status.name());
            ps.setInt(5, id);
            ps.executeUpdate();
        }
    }

    public void setStatus(Connection conn, int id, ProjectStatus status) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE projects SET status = ? WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Deletes the project and, through ON DELETE CASCADE, every work request about it. */
    public void delete(Connection conn, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM projects WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** How many projects are in each status (every status is present, with 0 when empty). Feeds the chart. */
    public Map<ProjectStatus, Integer> countByStatus(Connection conn) throws SQLException {
        Map<ProjectStatus, Integer> counts = new EnumMap<>(ProjectStatus.class);
        for (ProjectStatus s : ProjectStatus.values()) {
            counts.put(s, 0);
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT status, COUNT(*) AS n FROM projects GROUP BY status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(ProjectStatus.fromDatabase(rs.getString("status")), rs.getInt("n"));
            }
        }
        return counts;
    }

    private List<Project> query(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Project> list = new ArrayList<>();
                while (rs.next()) {
                    Project p = new Project();
                    p.setId(rs.getInt("id"));
                    p.setTitle(rs.getString("title"));
                    p.setDescription(rs.getString("description"));
                    p.setBudget(rs.getBigDecimal("budget"));
                    p.setOwnerId(rs.getInt("owner_id"));
                    p.setOwnerName(rs.getString("owner_name"));
                    p.setStatus(ProjectStatus.fromDatabase(rs.getString("status")));
                    Timestamp created = rs.getTimestamp("created_at");
                    p.setCreatedAt(created == null ? null : created.toLocalDateTime());
                    p.setPitchCount(rs.getInt("pitch_count"));
                    list.add(p);
                }
                return list;
            }
        }
    }
}
