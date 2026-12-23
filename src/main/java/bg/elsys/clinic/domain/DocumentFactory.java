package bg.elsys.clinic.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Creates the right kind of document for a {@link DocumentType}. Callers never write the
 * subclass names, so a new kind of document is one new class and one new case here.
 *
 * <p>This is the Factory Method pattern.
 */
public final class DocumentFactory {

    private DocumentFactory() {
    }

    public static MedicalDocument create(DocumentType type, Visit visit, DocumentDraft draft,
                                         String number, String verificationCode, LocalDateTime issuedAt) {
        return switch (type) {
            case REFERRAL -> new Referral(visit, number, verificationCode, issuedAt, draft.details());
            case MEDICAL_CERTIFICATE -> new MedicalCertificate(visit, number, verificationCode, issuedAt,
                    draft.details(), draft.validFrom(), draft.validTo());
            case SCHOOL_NOTE -> new SchoolNote(visit, number, verificationCode, issuedAt,
                    draft.details(), draft.validFrom(), draft.validTo());
            case SICK_LEAVE -> new SickLeave(visit, number, verificationCode, issuedAt,
                    draft.validFrom(), draft.validTo());
        };
    }
}
