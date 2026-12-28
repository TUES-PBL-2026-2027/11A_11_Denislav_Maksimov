package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.Attachment;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.AttachmentRepository;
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

    /** A file on the disk, with the name and the type to send it with. */
    public record StoredFile(Path path, String fileName, String contentType) {
    }

    public static final int MAX_MEGABYTES = 5;
    static final long MAX_BYTES = MAX_MEGABYTES * 1024L * 1024;
    private static final int MAX_NAME = 200;

    private final AttachmentRepository attachments;
    private final VisitAccess access;
    private final FileStorage files;
    private final AuditService audit;
    private final Clock clock;

    public AttachmentService(AttachmentRepository attachments, VisitAccess access, FileStorage files,
                             AuditService audit, Clock clock) {
        this.attachments = attachments;
        this.access = access;
        this.files = files;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Attachment attach(Long visitId, String doctorUsername, String originalName, byte[] content) {
        Visit visit = access.openOfDoctor(visitId, doctorUsername);
        if (content == null || content.length == 0) {
            throw new DomainRuleViolation("Файлът е празен");
        }
        if (content.length > MAX_BYTES) {
            throw new DomainRuleViolation("Файлът е по-голям от " + MAX_MEGABYTES + " MB");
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

    /** The file for the doctor of the visit. Reading it is logged for the patient. */
    @Transactional
    public StoredFile openForDoctor(Long attachmentId, String doctorUsername) {
        Attachment attachment = attachments.findById(attachmentId)
                .orElseThrow(() -> new DomainRuleViolation("Файлът не е намерен"));
        Appointment appointment = attachment.getVisit().getAppointment();
        access.requireDoctor(appointment, doctorUsername);
        audit.record(AuditAction.READ, "Attachment", attachmentId, appointment.getPatient().getId());
        return new StoredFile(files.resolve(attachment.getStoredName()), attachment.getFileName(),
                attachment.getContentType());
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
