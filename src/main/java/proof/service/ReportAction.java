package proof.service;

/** What Trust and Safety can do about a reported account. */
public enum ReportAction {

    REMOVE_VERIFICATION("Remove student verification", "Verification removed"),
    DISABLE_ACCOUNT("Disable account", "Account disabled");

    private final String label;
    private final String resolution;

    ReportAction(String label, String resolution) {
        this.label = label;
        this.resolution = resolution;
    }

    /** Text for the action drop-down. */
    public String getLabel() {
        return label;
    }

    /** Text stored on the report once the action is taken. */
    public String getResolution() {
        return resolution;
    }

    @Override
    public String toString() {
        return label;
    }
}
