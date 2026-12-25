package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.HasValidityPeriod;
import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.repository.MedicalDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The public check of a document. It shows only what an employer or school needs to know:
 * type, number, dates and whether the document is still valid. It never shows the diagnosis or the patient.
 */
@Service
public class DocumentVerificationService {

    private static final Pattern CODE = Pattern.compile("[0-9a-f]{32}");

    public record Verification(String type, String number, LocalDateTime issuedAt,
                               LocalDate validFrom, LocalDate validTo, boolean valid) {
    }

    private final MedicalDocumentRepository documents;
    private final AuditService audit;
    private final Clock clock;

    public DocumentVerificationService(MedicalDocumentRepository documents, AuditService audit, Clock clock) {
        this.documents = documents;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Optional<Verification> verify(String code) {
        if (code == null || !CODE.matcher(code).matches()) {
            return Optional.empty();
        }
        return documents.findByVerificationCode(code).map(this::describe);
    }

    private Verification describe(MedicalDocument document) {
        LocalDate today = LocalDate.now(clock);
        boolean valid = !(document instanceof HasValidityPeriod period) || period.isValidOn(today);
        audit.record(AuditAction.READ, "MedicalDocument", document.getId(), null);
        return new Verification(document.type().label(), document.getNumber(), document.getIssuedAt(),
                document.getValidFrom(), document.getValidTo(), valid);
    }
}
