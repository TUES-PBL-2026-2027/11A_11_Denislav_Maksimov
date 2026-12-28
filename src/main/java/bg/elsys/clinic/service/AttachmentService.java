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
        AllowedFileType type = requireAllowed(content);
        Attachment saved = attachments.save(new Attachment(visit, safeName(originalName), store(content),
                type.contentType(), content.length, LocalDateTime.now(clock)));
        audit.record(AuditAction.CREATE, "Attachment", saved.getId(), visit.getAppointment().getPatient().getId());
        return saved;
    }

    private static AllowedFileType requireAllowed(byte[] content) {
        if (content == null || content.length == 0) {
            throw new DomainRuleViolation("Файлът е празен");
        }
        if (content.length > MAX_BYTES) {
            throw new DomainRuleViolation("Файлът е по-голям от " + MAX_MEGABYTES + " MB");
        }
        return AllowedFileType.of(content)
                .orElseThrow(() -> new DomainRuleViolation("Допускат се само PDF, PNG и JPEG файлове"));
    }

    /** @return the name under which the file is kept */
    private String store(byte[] content) {
        try {
            return files.store(new ByteArrayInputStream(content));
        } catch (IOException failure) {
            throw new UncheckedIOException("Файлът не можа да се запише", failure);
        }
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
}
