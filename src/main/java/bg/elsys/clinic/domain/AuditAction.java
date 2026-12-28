package bg.elsys.clinic.domain;

/**
 * What was done to a record. A READ is logged too, because reading a medical card is also sensitive.
 */
public enum AuditAction {
    READ,
    CREATE,
    UPDATE,
    DELETE,
    SIGN_IN
}
