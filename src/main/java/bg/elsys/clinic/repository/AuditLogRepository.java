package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.AuditLogEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLogEntry, Long> {

    /** Everyone who read or changed this patient's medical data, newest first. */
    List<AuditLogEntry> findByPatientIdAndActionOrderByOccurredAtDesc(Long patientId, AuditAction action);

    List<AuditLogEntry> findByPatientIdOrderByOccurredAtDesc(Long patientId);
}
