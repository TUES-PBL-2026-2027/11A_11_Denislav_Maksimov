package bg.elsys.clinic.domain;

import jakarta.persistence.Entity;

import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * A sick leave (болничен) for a number of days, counted from the first day on.
 */
@Entity
public class SickLeave extends MedicalDocument implements HasValidityPeriod {

    static final int MAX_DAYS = 365;

    protected SickLeave() {
    }

    SickLeave(DocumentHeader header, DocumentDraft draft) {
        super(header, null, draft.validFrom(), draft.validTo());
        requirePeriod(draft.validFrom(), draft.validTo());
        if (days() > MAX_DAYS) {
            throw new IllegalArgumentException("Болничният не може да е за повече от " + MAX_DAYS + " дни");
        }
    }

    @Override
    public DocumentType type() {
        return DocumentType.SICK_LEAVE;
    }

    /** The number of days of the leave, counting both the first and the last day. */
    public final long days() {
        return ChronoUnit.DAYS.between(getValidFrom(), getValidTo()) + 1;
    }

    @Override
    protected List<String> bodyLines() {
        return List.of("Временна неработоспособност: " + days() + " дни",
                "От " + formatDate(getValidFrom()) + " до " + formatDate(getValidTo()));
    }
}
