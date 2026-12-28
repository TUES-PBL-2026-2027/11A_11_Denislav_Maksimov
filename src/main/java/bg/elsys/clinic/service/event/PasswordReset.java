package bg.elsys.clinic.service.event;

/**
 * Published when an administrator sets a new password, so that sessions opened with the old one are ended.
 */
public record PasswordReset(String username) {
}
