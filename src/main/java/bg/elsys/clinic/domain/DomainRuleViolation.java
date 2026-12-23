package bg.elsys.clinic.domain;

/**
 * A business rule was broken, for example a doctor is already booked at that time.
 * The message is in Bulgarian because the web pages show it to the user as it is.
 */
public class DomainRuleViolation extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DomainRuleViolation(String message) {
        super(message);
    }
}
