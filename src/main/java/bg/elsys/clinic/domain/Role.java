package bg.elsys.clinic.domain;

/**
 * What a signed-in person may do. Every account has exactly one role; the security
 * configuration checks it on the server for each page and API call.
 */
public enum Role {
    PATIENT("пациент"),
    DOCTOR("лекар"),
    NURSE("медицинска сестра"),
    RECEPTIONIST("рецепция"),
    CASHIER("каса"),
    ADMIN("администратор");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    /** Bulgarian text for the pages. */
    public String label() {
        return label;
    }

    /** Staff roles are the ones held by employees: everyone except patients. */
    public boolean isStaff() {
        return this != PATIENT;
    }
}
