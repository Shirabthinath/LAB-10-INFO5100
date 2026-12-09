package proof.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import proof.model.RequestStatus;
import proof.model.RequestType;
import proof.model.WorkRequest;
import proof.role.RoleType;

/**
 * Data access for work_requests, the messages that move between users.
 * A user's "work queue" is simply the rows where receiver_id is that user.
 */
public class WorkRequestDAO {

    private static final String SELECT =
            "SELECT wr.id, wr.type, wr.sender_id, s.full_name AS sender_name, s.verified AS sender_verified, "
            + "wr.receiver_id, r.full_name AS receiver_name, wr.project_id, p.title AS project_title, "
            + "p.budget AS project_budget, p.description AS project_description, "
            + "wr.subject_user_id, su.full_name AS subject_name, su.role AS subject_role, "
            + "su.verified AS subject_verified, su.active AS subject_active, "
            + "wr.message, wr.link, wr.amount, wr.rating, wr.resolution, wr.status, wr.created_at, wr.resolved_at, "
            + "(SELECT AVG(h.rating) FROM work_requests h WHERE h.type = 'HIRE' AND h.status = 'COMPLETED' "
            + "   AND h.receiver_id = wr.sender_id) AS sender_avg_rating "
            + "FROM work_requests wr "
            + "JOIN users s ON s.id = wr.sender_id "
            + "JOIN users r ON r.id = wr.receiver_id "
            + "LEFT JOIN projects p ON p.id = wr.project_id "
            + "LEFT JOIN users su ON su.id = wr.subject_user_id ";

    /** Creates a PENDING request from the fields of {@code r} (type, sender, receiver, project, subject, message, link, amount). */
    public int insert(Connection conn, WorkRequest r) throws SQLException {
        String sql = "INSERT INTO work_requests (type, sender_id, receiver_id, project_id, subject_user_id, "
                + "message, link, amount, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getType().name());
            ps.setInt(2, r.getSenderId());
            ps.setInt(3, r.getReceiverId());
            ps.setObject(4, r.getProjectId(), Types.INTEGER);
            ps.setObject(5, r.getSubjectUserId(), Types.INTEGER);
            ps.setString(6, r.getMessage());
            ps.setString(7, r.getLink());
            ps.setBigDecimal(8, r.getAmount());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** @param lock true to lock the row until the transaction ends (FOR UPDATE) */
    public Optional<WorkRequest> findById(Connection conn, int id, boolean lock) throws SQLException {
        List<WorkRequest> found = query(conn, SELECT + "WHERE wr.id = ?" + (lock ? " FOR UPDATE" : ""), id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** The receiver's work queue for one kind of request, newest first. */
    public List<WorkRequest> findByReceiver(Connection conn, int receiverId, RequestType type) throws SQLException {
        return query(conn, SELECT + "WHERE wr.receiver_id = ? AND wr.type = ? ORDER BY wr.id DESC",
                receiverId, type.name());
    }

    /** Requests of one kind that this user sent, newest first. */
    public List<WorkRequest> findBySender(Connection conn, int senderId, RequestType type) throws SQLException {
        return query(conn, SELECT + "WHERE wr.sender_id = ? AND wr.type = ? ORDER BY wr.id DESC",
                senderId, type.name());
    }

    /** All pitches for one project, oldest first. */
    public List<WorkRequest> findPitchesForProject(Connection conn, int projectId) throws SQLException {
        return query(conn, SELECT + "WHERE wr.project_id = ? AND wr.type = 'PITCH' ORDER BY wr.id", projectId);
    }

    /** The one request of this type about a project (a project has one POSTING and at most one HIRE). */
    public Optional<WorkRequest> findByProjectAndType(Connection conn, int projectId, RequestType type,
                                                      boolean lock) throws SQLException {
        List<WorkRequest> found = query(conn, SELECT + "WHERE wr.project_id = ? AND wr.type = ? ORDER BY wr.id LIMIT 1"
                + (lock ? " FOR UPDATE" : ""), projectId, type.name());
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** The most recent report about this user that Trust and Safety acted on (used to explain a restriction). */
    public Optional<WorkRequest> findLatestApprovedReportAbout(Connection conn, int subjectUserId) throws SQLException {
        List<WorkRequest> found = query(conn, SELECT
                + "WHERE wr.type = 'REPORT' AND wr.status = 'APPROVED' AND wr.subject_user_id = ? "
                + "ORDER BY wr.id DESC LIMIT 1", subjectUserId);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    public boolean pitchExists(Connection conn, int projectId, int senderId) throws SQLException {
        return exists(conn, "SELECT 1 FROM work_requests WHERE type = 'PITCH' AND project_id = ? AND sender_id = ?",
                projectId, senderId);
    }

    public boolean reportExists(Connection conn, int senderId, int subjectUserId) throws SQLException {
        return exists(conn, "SELECT 1 FROM work_requests WHERE type = 'REPORT' AND sender_id = ? AND subject_user_id = ?",
                senderId, subjectUserId);
    }

    /** Sets the status and the resolution text. PENDING clears the resolved time; any other status stamps it. */
    public void setStatus(Connection conn, int id, RequestStatus status, String resolution) throws SQLException {
        String sql = "UPDATE work_requests SET status = ?, resolution = ?, resolved_at = "
                + (status == RequestStatus.PENDING ? "NULL" : "NOW()") + " WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, resolution);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    /** Closes a HIRE: status COMPLETED, the 1-5 rating and the owner's comment. */
    public void complete(Connection conn, int id, int rating, String comment) throws SQLException {
        String sql = "UPDATE work_requests SET status = 'COMPLETED', rating = ?, resolution = ?, resolved_at = NOW() "
                + "WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rating);
            ps.setString(2, comment);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    /** Marks every other PENDING pitch on the project as REJECTED (used when a hire is accepted). */
    public void rejectOtherPendingPitches(Connection conn, int projectId, int exceptSenderId) throws SQLException {
        String sql = "UPDATE work_requests SET status = 'REJECTED', resolved_at = NOW() "
                + "WHERE type = 'PITCH' AND status = 'PENDING' AND project_id = ? AND sender_id <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, projectId);
            ps.setInt(2, exceptSenderId);
            ps.executeUpdate();
        }
    }

    /**
     * Re-sends a HIRE that was declined: the same row goes to a new student with a new amount.
     * (The table allows only one HIRE per project and owner.)
     */
    public void resetHire(Connection conn, int id, int receiverId, BigDecimal amount, String message) throws SQLException {
        String sql = "UPDATE work_requests SET receiver_id = ?, amount = ?, message = ?, status = 'PENDING', "
                + "rating = NULL, resolution = NULL, resolved_at = NULL, created_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, receiverId);
            ps.setBigDecimal(2, amount);
            ps.setString(3, message);
            ps.setInt(4, id);
            ps.executeUpdate();
        }
    }

    // ---------- helpers ----------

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

    private List<WorkRequest> query(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<WorkRequest> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    private WorkRequest map(ResultSet rs) throws SQLException {
        WorkRequest r = new WorkRequest();
        r.setId(rs.getInt("id"));
        r.setType(RequestType.fromDatabase(rs.getString("type")));
        r.setSenderId(rs.getInt("sender_id"));
        r.setSenderName(rs.getString("sender_name"));
        r.setSenderVerified(rs.getBoolean("sender_verified"));
        double avg = rs.getDouble("sender_avg_rating");
        r.setSenderAverageRating(rs.wasNull() ? null : avg);
        r.setReceiverId(rs.getInt("receiver_id"));
        r.setReceiverName(rs.getString("receiver_name"));
        int projectId = rs.getInt("project_id");
        r.setProjectId(rs.wasNull() ? null : projectId);
        r.setProjectTitle(rs.getString("project_title"));
        r.setProjectBudget(rs.getBigDecimal("project_budget"));
        r.setProjectDescription(rs.getString("project_description"));
        int subjectId = rs.getInt("subject_user_id");
        r.setSubjectUserId(rs.wasNull() ? null : subjectId);
        r.setSubjectName(rs.getString("subject_name"));
        String subjectRole = rs.getString("subject_role");
        r.setSubjectRole(subjectRole == null ? null : RoleType.fromDatabase(subjectRole));
        r.setSubjectVerified(rs.getBoolean("subject_verified"));
        r.setSubjectActive(rs.getBoolean("subject_active"));
        r.setMessage(rs.getString("message"));
        r.setLink(rs.getString("link"));
        r.setAmount(rs.getBigDecimal("amount"));
        int rating = rs.getInt("rating");
        r.setRating(rs.wasNull() ? null : rating);
        r.setResolution(rs.getString("resolution"));
        r.setStatus(RequestStatus.fromDatabase(rs.getString("status")));
        r.setCreatedAt(toLocal(rs.getTimestamp("created_at")));
        r.setResolvedAt(toLocal(rs.getTimestamp("resolved_at")));
        return r;
    }

    private static LocalDateTime toLocal(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }
}
