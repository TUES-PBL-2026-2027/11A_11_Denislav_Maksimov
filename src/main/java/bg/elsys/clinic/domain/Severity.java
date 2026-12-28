package bg.elsys.clinic.domain;

/**
 * How serious an allergy is. Used to decide how strongly a warning is shown.
 */
public enum Severity {
    LOW,
    MEDIUM,
    HIGH;

    /** The Bulgarian name shown to the user. */
    public String label() {
        return switch (this) {
            case LOW -> "лека";
            case MEDIUM -> "средна";
            case HIGH -> "тежка";
        };
    }
}
