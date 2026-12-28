package bg.elsys.clinic.service.event;

/**
 * Published when an employee is deactivated, so that their open sessions are ended.
 */
public record StaffDeactivated(String username) {
}
