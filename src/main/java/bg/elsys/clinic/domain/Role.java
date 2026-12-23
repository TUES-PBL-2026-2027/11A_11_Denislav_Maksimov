package bg.elsys.clinic.domain;

/**
 * What a signed-in person may do. Every account has exactly one role; the security
 * configuration checks it on the server for each page and API call.
 */
public enum Role {
    PATIENT,
    DOCTOR,
    NURSE,
    RECEPTIONIST,
    CASHIER,
    ADMIN;

    /** Staff roles are the ones held by employees: everyone except patients. */
    public boolean isStaff() {
        return this != PATIENT;
    }
}
