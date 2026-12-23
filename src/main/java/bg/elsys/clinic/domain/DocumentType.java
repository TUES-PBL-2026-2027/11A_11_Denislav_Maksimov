package bg.elsys.clinic.domain;

/**
 * The kinds of document a doctor can issue after a visit.
 */
public enum DocumentType {
    REFERRAL("Направление"),
    MEDICAL_CERTIFICATE("Медицинско удостоверение"),
    SCHOOL_NOTE("Бележка за училище или работа"),
    SICK_LEAVE("Болничен лист");

    private final String label;

    DocumentType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Referrals have no period of validity; the other documents have one. */
    public boolean hasValidityPeriod() {
        return this != REFERRAL;
    }
}
