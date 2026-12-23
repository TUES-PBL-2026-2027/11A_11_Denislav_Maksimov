package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * One line in the audit log: who did what to which record, and when.
 * The log is only added to, never edited.
 */
@Entity
@Table(name = "audit_log")
public class AuditLogEntry extends BaseEntity {

    @Column(nullable = false, length = 32)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AuditAction action;

    @Column(nullable = false, length = 40)
    private String entity;

    @Column(name = "entity_id")
    private Long entityId;

    /** The patient whose medical data was touched, so the patient can see who read their card. */
    @Column(name = "patient_id")
    private Long patientId;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    protected AuditLogEntry() {
    }

    public AuditLogEntry(String username, AuditAction action, String entity, Long entityId,
                         Long patientId, LocalDateTime occurredAt) {
        this.username = username;
        this.action = action;
        this.entity = entity;
        this.entityId = entityId;
        this.patientId = patientId;
        this.occurredAt = occurredAt;
    }

    public String getUsername() {
        return username;
    }

    public AuditAction getAction() {
        return action;
    }

    public String getEntity() {
        return entity;
    }

    public Long getEntityId() {
        return entityId;
    }

    public Long getPatientId() {
        return patientId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }
}
