package proof.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import proof.dao.DataAccessException;
import proof.dao.ProjectDAO;
import proof.dao.UserDAO;
import proof.dao.WorkRequestDAO;
import proof.db.DatabaseConnector;
import proof.model.Project;
import proof.model.ProjectStatus;
import proof.model.RequestStatus;
import proof.model.RequestType;
import proof.model.User;
import proof.model.WorkRequest;
import proof.role.RoleType;

/**
 * The hiring flow between the two enterprises:
 * PITCH (student to owner), HIRE (owner to student), then accept, complete and rate.
 *
 * Project status follows the flow: APPROVED -> HIRED (owner hires) -> COMPLETED (owner rates).
 * If the student declines, the project goes back to APPROVED.
 */
public class PitchService {

    private final DatabaseConnector db;
    private final ProjectDAO projects;
    private final WorkRequestDAO requests;
    private final UserDAO users;

    public PitchService() {
        this(DatabaseConnector.getInstance(), new ProjectDAO(), new WorkRequestDAO(), new UserDAO());
    }

    public PitchService(DatabaseConnector db, ProjectDAO projects, WorkRequestDAO requests, UserDAO users) {
        this.db = db;
        this.projects = projects;
        this.requests = requests;
        this.users = users;
    }

    // ---------- Student ----------

    /** Sends a PITCH to the project's owner. Only verified students can pitch, once per project. */
    public int sendPitch(User student, int projectId, String message, String link) {
        Access.require(student, RoleType.STUDENT);
        String text = Validation.text(message, "Message", 10, 1000);
        String url = Validation.link(link);
        try {
            return db.transaction("Could not send the pitch", conn -> {
                User fresh = users.findById(conn, student.getId())
                        .orElseThrow(() -> new BusinessRuleException("Your account no longer exists."));
                if (!fresh.isActive()) {
                    throw new BusinessRuleException("Your account is disabled.");
                }
                if (!fresh.isVerified()) {
                    throw new BusinessRuleException(
                            "Your student verification was removed, so you cannot send pitches right now.");
                }
                Project p = projects.findById(conn, projectId, false)
                        .orElseThrow(() -> new BusinessRuleException("That project no longer exists."));
                if (p.getStatus() != ProjectStatus.APPROVED) {
                    throw new BusinessRuleException("This project is not open for pitches.");
                }
                if (requests.pitchExists(conn, projectId, student.getId())) {
                    throw new BusinessRuleException("You already sent a pitch for this project.");
                }
                WorkRequest pitch = new WorkRequest();
                pitch.setType(RequestType.PITCH);
                pitch.setSenderId(student.getId());
                pitch.setReceiverId(p.getOwnerId());
                pitch.setProjectId(projectId);
                pitch.setMessage(text);
                pitch.setLink(url);
                return requests.insert(conn, pitch);
            });
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("You already sent a pitch for this project.");
            }
            throw e;
        }
    }

    /** Pitches this student sent. */
    public List<WorkRequest> listMyPitches(User student) {
        Access.require(student, RoleType.STUDENT);
        return db.read("Could not load your pitches",
                conn -> requests.findBySender(conn, student.getId(), RequestType.PITCH));
    }

    /** Hire offers this student received (their work queue of HIRE requests). */
    public List<WorkRequest> listOffers(User student) {
        Access.require(student, RoleType.STUDENT);
        return db.read("Could not load your offers",
                conn -> requests.findByReceiver(conn, student.getId(), RequestType.HIRE));
    }

    /** The student says yes. The project stays HIRED and the owner's other pending pitches are closed. */
    public void acceptOffer(User student, int hireId) {
        Access.require(student, RoleType.STUDENT);
        db.transaction("Could not accept the offer", conn -> {
            WorkRequest hire = pendingHireFor(conn, student, hireId);
            requests.setStatus(conn, hireId, RequestStatus.ACCEPTED, null);
            requests.rejectOtherPendingPitches(conn, hire.getProjectId(), student.getId());
            return null;
        });
    }

    /** The student says no. The project opens again, so the owner can hire someone else. */
    public void declineOffer(User student, int hireId) {
        Access.require(student, RoleType.STUDENT);
        db.transaction("Could not decline the offer", conn -> {
            WorkRequest hire = pendingHireFor(conn, student, hireId);
            requests.setStatus(conn, hireId, RequestStatus.REJECTED, null);
            for (WorkRequest pitch : requests.findPitchesForProject(conn, hire.getProjectId())) {
                if (pitch.getSenderId() == student.getId()) {
                    requests.setStatus(conn, pitch.getId(), RequestStatus.REJECTED, null);
                }
            }
            projects.setStatus(conn, hire.getProjectId(), ProjectStatus.APPROVED);
            return null;
        });
    }

    private WorkRequest pendingHireFor(java.sql.Connection conn, User student, int hireId) throws java.sql.SQLException {
        WorkRequest hire = requests.findById(conn, hireId, true)
                .orElseThrow(() -> new BusinessRuleException("That offer no longer exists."));
        if (hire.getType() != RequestType.HIRE || hire.getReceiverId() != student.getId()) {
            throw new BusinessRuleException("That offer is not addressed to you.");
        }
        if (hire.getStatus() != RequestStatus.PENDING) {
            throw new BusinessRuleException("That offer was already answered.");
        }
        return hire;
    }

    // ---------- Business Owner ----------

    /** Pitches for one of the owner's projects. */
    public List<WorkRequest> listPitchesForProject(User owner, int projectId) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        return db.read("Could not load the pitches", conn -> {
            Project p = projects.findById(conn, projectId, false)
                    .orElseThrow(() -> new BusinessRuleException("That project no longer exists."));
            if (p.getOwnerId() != owner.getId()) {
                throw new BusinessRuleException("That is not your project.");
            }
            return requests.findPitchesForProject(conn, projectId);
        });
    }

    public void rejectPitch(User owner, int pitchId) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        db.transaction("Could not reject the pitch", conn -> {
            requirePendingPitch(conn, owner, pitchId);
            requests.setStatus(conn, pitchId, RequestStatus.REJECTED, null);
            return null;
        });
    }

    /**
     * Hires the student behind a pitch: the pitch becomes ACCEPTED, a HIRE request goes to the student
     * with the agreed amount, and the project becomes HIRED. All of it happens in one transaction.
     * @return the id of the HIRE request
     */
    public int hire(User owner, int pitchId, String amountText) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        BigDecimal amount = Validation.money(amountText, "Agreed amount");
        return db.transaction("Could not hire the student", conn -> {
            WorkRequest pitch = requirePendingPitch(conn, owner, pitchId);
            Project project = projects.findById(conn, pitch.getProjectId(), true)
                    .orElseThrow(() -> new BusinessRuleException("That project no longer exists."));
            if (project.getStatus() != ProjectStatus.APPROVED) {
                throw new BusinessRuleException("This project is not open for hiring.");
            }
            User student = users.findById(conn, pitch.getSenderId())
                    .orElseThrow(() -> new BusinessRuleException("That student no longer exists."));
            if (!student.isActive() || !student.isVerified()) {
                throw new BusinessRuleException("This student is not verified right now, so you cannot hire them.");
            }
            requests.setStatus(conn, pitchId, RequestStatus.ACCEPTED, null);

            String text = "We would like to hire you for: " + project.getTitle();
            Optional<WorkRequest> earlier = requests.findByProjectAndType(conn, project.getId(), RequestType.HIRE, true);
            int hireId;
            if (earlier.isPresent()) {
                // an earlier offer for this project was declined: reuse its row for the new student
                hireId = earlier.get().getId();
                requests.resetHire(conn, hireId, student.getId(), amount, text);
            } else {
                WorkRequest hire = new WorkRequest();
                hire.setType(RequestType.HIRE);
                hire.setSenderId(owner.getId());
                hire.setReceiverId(student.getId());
                hire.setProjectId(project.getId());
                hire.setMessage(text);
                hire.setAmount(amount);
                hireId = requests.insert(conn, hire);
            }
            projects.setStatus(conn, project.getId(), ProjectStatus.HIRED);
            return hireId;
        });
    }

    private WorkRequest requirePendingPitch(java.sql.Connection conn, User owner, int pitchId) throws java.sql.SQLException {
        WorkRequest pitch = requests.findById(conn, pitchId, true)
                .orElseThrow(() -> new BusinessRuleException("That pitch no longer exists."));
        if (pitch.getType() != RequestType.PITCH || pitch.getReceiverId() != owner.getId()) {
            throw new BusinessRuleException("That pitch is not addressed to you.");
        }
        if (pitch.getStatus() != RequestStatus.PENDING) {
            throw new BusinessRuleException("Only a pending pitch can be hired or rejected.");
        }
        return pitch;
    }

    /** Hire offers this owner sent (pending, accepted, declined and completed). */
    public List<WorkRequest> listHires(User owner) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        return db.read("Could not load your hires",
                conn -> requests.findBySender(conn, owner.getId(), RequestType.HIRE));
    }

    /** After the work is delivered: save the 1-5 rating and a comment, and close the project. */
    public void complete(User owner, int hireId, int rating, String comment) {
        Access.require(owner, RoleType.BUSINESS_OWNER);
        Validation.rating(rating);
        String note = Validation.text(comment, "Comment", 0, 255);
        db.transaction("Could not complete the project", conn -> {
            WorkRequest hire = requests.findById(conn, hireId, true)
                    .orElseThrow(() -> new BusinessRuleException("That job no longer exists."));
            if (hire.getType() != RequestType.HIRE || hire.getSenderId() != owner.getId()) {
                throw new BusinessRuleException("That is not one of your jobs.");
            }
            if (hire.getStatus() != RequestStatus.ACCEPTED) {
                throw new BusinessRuleException("Only a job the student accepted can be marked complete.");
            }
            requests.complete(conn, hireId, rating, note.isEmpty() ? null : note);
            projects.setStatus(conn, hire.getProjectId(), ProjectStatus.COMPLETED);
            return null;
        });
    }
}
