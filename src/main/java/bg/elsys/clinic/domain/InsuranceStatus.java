package bg.elsys.clinic.domain;

/**
 * How the patient is insured. It decides how much of a service the NHIF pays.
 */
public enum InsuranceStatus {
    /** Insured: the NHIF pays the service's coverage percentage. */
    INSURED,
    /** Not insured: the patient pays the full price. */
    UNINSURED,
    /** Exempt by law (for example some children and pensioners): the service is free for the patient. */
    EXEMPT;

    /** The Bulgarian name shown to the user. */
    public String label() {
        return switch (this) {
            case INSURED -> "осигурен";
            case UNINSURED -> "неосигурен";
            case EXEMPT -> "освободен от плащане";
        };
    }
}
