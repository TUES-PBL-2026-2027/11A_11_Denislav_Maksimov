package bg.elsys.clinic.service;

import bg.elsys.clinic.config.ClinicProperties;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DocumentDraft;
import bg.elsys.clinic.domain.DocumentHeader;
import bg.elsys.clinic.domain.DocumentType;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.DocumentNumbers;
import bg.elsys.clinic.repository.MedicalDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

/**
 * Issues sick leaves, certificates, school notes and referrals for a closed visit. Each document gets a
 * number and a random verification code; the PDF carries a QR code that opens the public check page.
 */
@Service
public class DocumentService {

    private static final int VERIFICATION_CODE_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MedicalDocumentRepository documents;
    private final DocumentNumbers numbers;
    private final DocumentRenderer renderer;
    private final VisitAccess access;
    private final AuditService audit;
    private final ClinicProperties properties;
    private final Clock clock;

    public DocumentService(MedicalDocumentRepository documents, DocumentNumbers numbers,
                           DocumentRenderer renderer, VisitAccess access, AuditService audit,
                           ClinicProperties properties, Clock clock) {
        this.documents = documents;
        this.numbers = numbers;
        this.renderer = renderer;
        this.access = access;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public MedicalDocument issue(Long visitId, String doctorUsername, DocumentType type, DocumentDraft draft) {
        Visit visit = access.ofDoctor(visitId, doctorUsername);
        if (!visit.isLocked()) {
            throw new DomainRuleViolation("Документът се издава след приключване на визитата");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        String number = numbers.next(type.numberPrefix(), now.getYear());
        MedicalDocument saved = documents.save(
                type.create(new DocumentHeader(visit, number, newVerificationCode(), now), draft));
        audit.record(AuditAction.CREATE, "MedicalDocument", saved.getId(), visit.getAppointment().getPatient().getId());
        return saved;
    }

    /** The PDF for the doctor who issued it. Printing is logged for the patient. */
    @Transactional
    public PrintedFile pdfForDoctor(Long documentId, String doctorUsername) {
        MedicalDocument document = get(documentId);
        access.requireDoctor(document.getVisit().getAppointment(), doctorUsername);
        return print(document);
    }

    /** The PDF for the patient it was issued to. */
    @Transactional
    public PrintedFile pdfForPatient(Long documentId, Long patientId) {
        MedicalDocument document = get(documentId);
        access.requirePatient(document.getVisit().getAppointment(), patientId);
        return print(document);
    }

    private PrintedFile print(MedicalDocument document) {
        audit.record(AuditAction.READ, "MedicalDocument", document.getId(),
                document.getVisit().getAppointment().getPatient().getId());
        return new PrintedFile(document.getNumber(), renderer.render(document, verificationUri(document)));
    }

    private MedicalDocument get(Long documentId) {
        return documents.findById(documentId)
                .orElseThrow(() -> new DomainRuleViolation("Документът не е намерен"));
    }

    @Transactional(readOnly = true)
    public List<MedicalDocument> forVisit(Visit visit) {
        return documents.findByVisitOrderByIssuedAtAsc(visit);
    }

    /** All documents of a patient; those of the newest visit are first. */
    @Transactional(readOnly = true)
    public List<MedicalDocument> forPatient(Patient patient) {
        return documents.findByPatient(patient);
    }

    private URI verificationUri(MedicalDocument document) {
        return URI.create(properties.verificationBaseUrl() + "/" + document.getVerificationCode());
    }

    private static String newVerificationCode() {
        byte[] bytes = new byte[VERIFICATION_CODE_BYTES];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
