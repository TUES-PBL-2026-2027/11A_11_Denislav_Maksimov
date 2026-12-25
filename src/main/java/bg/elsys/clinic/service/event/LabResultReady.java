package bg.elsys.clinic.service.event;

/**
 * Published when a laboratory result is entered, so that the patient is told.
 */
public record LabResultReady(Long patientId, String testName, boolean outOfRange) {
}
