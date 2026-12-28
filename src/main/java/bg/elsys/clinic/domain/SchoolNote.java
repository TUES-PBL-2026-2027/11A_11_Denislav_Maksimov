package bg.elsys.clinic.domain;

import jakarta.persistence.Entity;

import java.util.List;

/**
 * A note for school or work that excuses an absence for a period.
 */
@Entity
public class SchoolNote extends MedicalDocument implements HasValidityPeriod {

    protected SchoolNote() {
    }

    SchoolNote(DocumentHeader header, DocumentDraft draft) {
        super(header, draft.details(), draft.validFrom(), draft.validTo());
        requirePeriod(draft.validFrom(), draft.validTo());
    }

    @Override
    public DocumentType type() {
        return DocumentType.SCHOOL_NOTE;
    }

    @Override
    protected List<String> bodyLines() {
        String absence = "Отсъствие от " + formatDate(getValidFrom()) + " до " + formatDate(getValidTo());
        return details() == null ? List.of(absence) : List.of(absence, details());
    }
}
