package bg.elsys.clinic.domain;

/**
 * Where a laboratory order is: waiting, being tested, or the result is in.
 */
public enum LabOrderStatus {
    ORDERED,
    IN_PROGRESS,
    RESULT_READY
}
