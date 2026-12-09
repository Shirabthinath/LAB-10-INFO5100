package proof.model;

/** Status words of a work request. They match work_requests.status. */
public enum RequestStatus {
    PENDING, APPROVED, REJECTED, ACCEPTED, COMPLETED;

    /** Converts the text stored in the database into the enum. */
    public static RequestStatus fromDatabase(String value) {
        return RequestStatus.valueOf(value.trim().toUpperCase());
    }
}
