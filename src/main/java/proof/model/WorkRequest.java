package proof.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import proof.role.RoleType;

/**
 * One row of the work_requests table: a message that moves from a sender to a receiver.
 * The extra "display" fields (names, project title, ratings) come from joins, so a screen
 * can show a row without asking the database again.
 */
public class WorkRequest {

    private int id;
    private RequestType type;
    private int senderId;
    private String senderName;
    private boolean senderVerified;
    private Double senderAverageRating;   // average of the sender's completed jobs, null if none
    private int receiverId;
    private String receiverName;
    private Integer projectId;
    private String projectTitle;
    private BigDecimal projectBudget;
    private String projectDescription;
    private Integer subjectUserId;        // REPORT only: the user being reported
    private String subjectName;
    private RoleType subjectRole;
    private boolean subjectVerified;
    private boolean subjectActive;
    private String message;
    private String link;
    private BigDecimal amount;
    private Integer rating;
    private String resolution;
    private RequestStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public RequestType getType() {
        return type;
    }

    public void setType(RequestType type) {
        this.type = type;
    }

    public int getSenderId() {
        return senderId;
    }

    public void setSenderId(int senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public boolean isSenderVerified() {
        return senderVerified;
    }

    public void setSenderVerified(boolean senderVerified) {
        this.senderVerified = senderVerified;
    }

    public Double getSenderAverageRating() {
        return senderAverageRating;
    }

    public void setSenderAverageRating(Double senderAverageRating) {
        this.senderAverageRating = senderAverageRating;
    }

    public int getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(int receiverId) {
        this.receiverId = receiverId;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public BigDecimal getProjectBudget() {
        return projectBudget;
    }

    public void setProjectBudget(BigDecimal projectBudget) {
        this.projectBudget = projectBudget;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
    }

    public Integer getSubjectUserId() {
        return subjectUserId;
    }

    public void setSubjectUserId(Integer subjectUserId) {
        this.subjectUserId = subjectUserId;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public RoleType getSubjectRole() {
        return subjectRole;
    }

    public void setSubjectRole(RoleType subjectRole) {
        this.subjectRole = subjectRole;
    }

    public boolean isSubjectVerified() {
        return subjectVerified;
    }

    public void setSubjectVerified(boolean subjectVerified) {
        this.subjectVerified = subjectVerified;
    }

    public boolean isSubjectActive() {
        return subjectActive;
    }

    public void setSubjectActive(boolean subjectActive) {
        this.subjectActive = subjectActive;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getLink() {
        return link;
    }

    public void setLink(String link) {
        this.link = link;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getResolution() {
        return resolution;
    }

    public void setResolution(String resolution) {
        this.resolution = resolution;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}
