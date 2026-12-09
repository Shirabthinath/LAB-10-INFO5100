package proof.model;

/** Kinds of work request. The names match the work_requests.type column. */
public enum RequestType {
    POSTING, PITCH, HIRE, REPORT;

    /** Converts the text stored in the database into the enum. */
    public static RequestType fromDatabase(String value) {
        return RequestType.valueOf(value.trim().toUpperCase());
    }
}
