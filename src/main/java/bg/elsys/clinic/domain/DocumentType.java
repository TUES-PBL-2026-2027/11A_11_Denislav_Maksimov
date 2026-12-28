package bg.elsys.clinic.domain;

import java.util.function.BiFunction;

/**
 * The kinds of document a doctor can issue after a visit.
 *
 * <p>This is the Factory Method pattern: each kind knows how to create its own document, so callers never
 * write the subclass names. A new kind is one new class and one new constant here; no existing method changes.
 */
public enum DocumentType {
    REFERRAL("Направление", "REF", Referral::new),
    MEDICAL_CERTIFICATE("Медицинско удостоверение", "CERT", MedicalCertificate::new),
    SCHOOL_NOTE("Бележка за училище или работа", "SCH", SchoolNote::new),
    SICK_LEAVE("Болничен лист", "SL", SickLeave::new);

    private final String label;
    private final String numberPrefix;
    private final BiFunction<DocumentHeader, DocumentDraft, MedicalDocument> constructor;

    DocumentType(String label, String numberPrefix,
                 BiFunction<DocumentHeader, DocumentDraft, MedicalDocument> constructor) {
        this.label = label;
        this.numberPrefix = numberPrefix;
        this.constructor = constructor;
    }

    /** Creates a document of this kind. A draft with missing or wrong values is refused. */
    public MedicalDocument create(DocumentHeader header, DocumentDraft draft) {
        return constructor.apply(header, draft);
    }

    public String label() {
        return label;
    }

    /** The start of the document's number, for example SL in SL-2026-001000. */
    public String numberPrefix() {
        return numberPrefix;
    }
}
