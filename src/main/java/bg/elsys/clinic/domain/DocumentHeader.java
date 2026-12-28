package bg.elsys.clinic.domain;

import java.time.LocalDateTime;

/**
 * What the system gives to every document, whatever its kind: the visit, the number, the code for the
 * public check and the time of issue.
 */
public record DocumentHeader(Visit visit, String number, String verificationCode, LocalDateTime issuedAt) {
}
