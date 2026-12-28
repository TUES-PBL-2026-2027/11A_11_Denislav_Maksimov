package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.AuditLogEntry;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.repository.AuditLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Writes the audit log: every read or change of medical data is recorded with the user who did it.
 */
@Service
public class AuditService {

    static final String SYSTEM_ACTOR = "system";

    private final AuditLogRepository auditLog;
    private final Clock clock;

    public AuditService(AuditLogRepository auditLog, Clock clock) {
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @Transactional
    public void record(AuditAction action, String entity, Long entityId, Long patientId) {
        auditLog.save(new AuditLogEntry(currentUsername(), action, entity, entityId, patientId,
                LocalDateTime.now(clock)));
    }

    /** Everyone who read or changed the given patient's data, newest first. */
    @Transactional(readOnly = true)
    public List<AuditLogEntry> entriesForPatient(Long patientId) {
        return auditLog.findByPatientIdOrderByOccurredAtDesc(patientId);
    }

    /** Everyone except the patient who read or changed the patient's data, newest first. */
    @Transactional(readOnly = true)
    public List<AuditLogEntry> entriesByOthers(Patient patient) {
        String own = patient.getUserAccount().getUsername();
        return entriesForPatient(patient.getId()).stream()
                .filter(entry -> !own.equals(entry.getUsername()))
                .toList();
    }

    /** Who created and changed one record, oldest first. Plain reads are left out. */
    @Transactional(readOnly = true)
    public List<AuditLogEntry> changesOf(String entity, Long entityId) {
        return auditLog.findByEntityAndEntityIdAndActionNotOrderByOccurredAtAsc(entity, entityId, AuditAction.READ);
    }

    static String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return SYSTEM_ACTOR;
        }
        return authentication.getName();
    }
}
