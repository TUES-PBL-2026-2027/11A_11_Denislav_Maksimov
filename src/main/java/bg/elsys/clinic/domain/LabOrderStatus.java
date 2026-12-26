package bg.elsys.clinic.domain;

/**
 * Where a laboratory order is: waiting, being tested, or the result is in.
 */
public enum LabOrderStatus {
    ORDERED("поръчан"),
    IN_PROGRESS("в процес"),
    RESULT_READY("готов");

    private final String label;

    LabOrderStatus(String label) {
        this.label = label;
    }

    /** Bulgarian text for the pages. */
    public String label() {
        return label;
    }
}
