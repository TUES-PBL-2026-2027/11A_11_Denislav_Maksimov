package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Attachment;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.AttachmentRepository;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Files attached to a visit (scans, lab papers, photos). Only PDF, PNG and JPEG are accepted, and the type
 * is taken from the file's first bytes, not from the name or the browser.
 */
@Service
public class AttachmentService {

    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_NAME = 200;

    private final AttachmentRepository attachments;
    private final VisitRepository visits;
    private final FileStorage files;
    private final AuditService audit;
    private final Clock clock;

    public AttachmentService(AttachmentRepository attachments, VisitRepository visits, FileStorage files,
                             AuditService audit, Clock clock) {
        this.attachments = attachments;
        this.visits = visits;
        this.files = files;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Attachment attach(Long visitId, String originalName, byte[] content) {
        Visit visit = visits.findById(visitId)
                .orElseThrow(() -> new DomainRuleViolation("Визитата не е намерена"));
        if (visit.isLocked()) {
            throw new DomainRuleViolation("Визитата е заключена; файлове не може да се добавят");
        }
        if (content == null || content.length == 0) {
            throw new DomainRuleViolation("Файлът е празен");
        }
        if (content.length > MAX_BYTES) {
            throw new DomainRuleViolation("Файлът е по-голям от 5 MB");
        }
        String contentType = sniff(content);
        if (contentType == null) {
            throw new DomainRuleViolation("Допускат се само PDF, PNG и JPEG файлове");
        }
        String storedName;
        try {
            storedName = files.store(new ByteArrayInputStream(content));
        } catch (IOException e) {
            throw new UncheckedIOException("Файлът не можа да се запише", e);
        }
        Attachment saved = attachments.save(new Attachment(visit, safeName(originalName), storedName, contentType,
                content.length, LocalDateTime.now(clock)));
        audit.record(AuditAction.CREATE, "Attachment", saved.getId(), visit.getAppointment().getPatient().getId());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Attachment> forVisit(Visit visit) {
        return attachments.findByVisitOrderByUploadedAtAsc(visit);
    }

    @Transactional(readOnly = true)
    public Attachment attachment(Long attachmentId) {
        return attachments.findById(attachmentId)
                .orElseThrow(() -> new DomainRuleViolation("Файлът не е намерен"));
    }

    /** Where the file is on disk. Reading it is logged for the patient. */
    @Transactional
    public Path file(Long attachmentId) {
        Attachment attachment = attachments.findById(attachmentId)
                .orElseThrow(() -> new DomainRuleViolation("Файлът не е намерен"));
        audit.record(AuditAction.READ, "Attachment", attachmentId,
                attachment.getVisit().getAppointment().getPatient().getId());
        return files.resolve(attachment.getStoredName());
    }

    /** The original name without folders or control characters, shortened to a safe length. */
    static String safeName(String raw) {
        String name = raw == null ? "" : raw.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").trim();
        if (name.isEmpty()) {
            name = "file";
        }
        return name.length() > MAX_NAME ? name.substring(name.length() - MAX_NAME) : name;
    }

    /** The content type of a file from its magic bytes, or null when the type is not allowed. */
    static String sniff(byte[] b) {
        if (startsWith(b, 0x25, 0x50, 0x44, 0x46)) {                       // %PDF
            return "application/pdf";
        }
        if (startsWith(b, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) { // PNG signature
            return "image/png";
        }
        if (startsWith(b, 0xFF, 0xD8, 0xFF)) {                             // JPEG
            return "image/jpeg";
        }
        return null;
    }

    private static boolean startsWith(byte[] content, int... signature) {
        if (content.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((content[i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
