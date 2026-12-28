package bg.elsys.clinic.domain;

import jakarta.persistence.Entity;

import java.util.List;

/**
 * A medical certificate for a stated purpose, valid for a period.
 */
@Entity
public class MedicalCertificate extends MedicalDocument implements HasValidityPeriod {

    protected MedicalCertificate() {
    }

    MedicalCertificate(DocumentHeader header, DocumentDraft draft) {
        super(header, Texts.required(draft.details(), "Посочете целта"), draft.validFrom(), draft.validTo());
        requirePeriod(draft.validFrom(), draft.validTo());
    }

    @Override
    public DocumentType type() {
        return DocumentType.MEDICAL_CERTIFICATE;
    }

    @Override
    protected List<String> bodyLines() {
        return List.of("Цел: " + details(),
                "Валиден от " + formatDate(getValidFrom()) + " до " + formatDate(getValidTo()));
    }
}
