package bg.elsys.clinic.service;

import bg.elsys.clinic.config.ClinicProperties;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DocumentDraft;
import bg.elsys.clinic.domain.DocumentFactory;
import bg.elsys.clinic.domain.DocumentType;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.DocumentNumbers;
import bg.elsys.clinic.repository.MedicalDocumentRepository;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

/**
 * Issues sick leaves, certificates, school notes and referrals for a closed visit. Each document gets a
 * number and a random verification code; the PDF carries a QR code that opens the public check page.
 */
@Service
public class DocumentService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final MedicalDocumentRepository documents;
    private final VisitRepository visits;
    private final DocumentNumbers numbers;
    private final DocumentRenderer renderer;
    private final StaffService staff;
    private final AuditService audit;
    private final ClinicProperties properties;
    private final Clock clock;

    public DocumentService(MedicalDocumentRepository documents, VisitRepository visits, DocumentNumbers numbers,
                           DocumentRenderer renderer, StaffService staff, AuditService audit,
                           ClinicProperties properties, Clock clock) {
        this.documents = documents;
        this.visits = visits;
        this.numbers = numbers;
        this.renderer = renderer;
        this.staff = staff;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public MedicalDocument issue(Long visitId, String doctorUsername, DocumentType type, DocumentDraft draft) {
        Visit visit = visits.findById(visitId)
                .orElseThrow(() -> new DomainRuleViolation("Визитата не е намерена"));
        if (!visit.getAppointment().getDoctor().getId().equals(staff.getByUsername(doctorUsername).getId())) {
            throw new AccessDeniedException("Документ може да издаде само лекарят на визитата");
        }
        if (!visit.isLocked()) {
            throw new DomainRuleViolation("Документът се издава след приключване на визитата");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        String number = numbers.next(prefixOf(type), now.getYear());
        MedicalDocument document = DocumentFactory.create(type, visit, draft, number, newVerificationCode(), now);
        MedicalDocument saved = documents.save(document);
        audit.record(AuditAction.CREATE, "MedicalDocument", saved.getId(), visit.getAppointment().getPatient().getId());
        return saved;
    }

    /** The PDF of a document. The caller must already have checked who may see the patient's file. */
    @Transactional
    public byte[] pdf(Long documentId) {
        MedicalDocument document = get(documentId);
        audit.record(AuditAction.READ, "MedicalDocument", documentId,
                document.getVisit().getAppointment().getPatient().getId());
        return renderer.render(document, verificationUri(document));
    }

    @Transactional(readOnly = true)
    public MedicalDocument get(Long documentId) {
        return documents.findById(documentId)
                .orElseThrow(() -> new DomainRuleViolation("Документът не е намерен"));
    }

    @Transactional(readOnly = true)
    public List<MedicalDocument> forVisit(Visit visit) {
        return documents.findByVisitOrderByIssuedAtAsc(visit);
    }

    URI verificationUri(MedicalDocument document) {
        return URI.create(properties.verificationBaseUrl() + "/" + document.getVerificationCode());
    }

    private static String prefixOf(DocumentType type) {
        return switch (type) {
            case REFERRAL -> "REF";
            case MEDICAL_CERTIFICATE -> "CERT";
            case SCHOOL_NOTE -> "SCH";
            case SICK_LEAVE -> "SL";
        };
    }

    private static String newVerificationCode() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
