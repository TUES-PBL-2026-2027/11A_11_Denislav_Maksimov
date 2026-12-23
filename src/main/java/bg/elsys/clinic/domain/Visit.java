package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * The medical examination that belongs to one appointment: complaints, diagnosis and treatment.
 * Once the visit is closed it is locked and cannot be changed.
 */
@Entity
@Table(name = "visit")
public class Visit extends BaseEntity {

    static final int MAX_TEXT_LENGTH = 2000;

    @OneToOne(optional = false)
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;

    @Column(length = MAX_TEXT_LENGTH)
    private String complaint;

    @ManyToOne
    @JoinColumn(name = "diagnosis_code")
    private Icd10Code diagnosis;

    @Column(length = MAX_TEXT_LENGTH)
    private String treatment;

    @Column(length = MAX_TEXT_LENGTH)
    private String recommendations;

    @Column(name = "locked_at")
    private LocalDateTime lockedAt;

    protected Visit() {
    }

    public Visit(Appointment appointment) {
        this.appointment = Objects.requireNonNull(appointment, "appointment");
    }

    public void updateExamination(String complaint, Icd10Code diagnosis, String treatment, String recommendations) {
        requireOpen();
        this.complaint = limit(complaint);
        this.diagnosis = diagnosis;
        this.treatment = limit(treatment);
        this.recommendations = limit(recommendations);
    }

    /** Closes the visit. A diagnosis is required, and after this the visit cannot be edited. */
    public void close(LocalDateTime now) {
        requireOpen();
        if (diagnosis == null) {
            throw new DomainRuleViolation("Визитата не може да се затвори без диагноза по МКБ-10");
        }
        this.lockedAt = Objects.requireNonNull(now, "now");
    }

    public boolean isLocked() {
        return lockedAt != null;
    }

    private void requireOpen() {
        if (isLocked()) {
            throw new DomainRuleViolation("Визитата е заключена и не може да се променя");
        }
    }

    private static String limit(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("Текстът е твърде дълъг (над " + MAX_TEXT_LENGTH + " знака)");
        }
        return trimmed;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public Icd10Code getDiagnosis() {
        return diagnosis;
    }

    public String getComplaint() {
        return complaint;
    }

    public String getTreatment() {
        return treatment;
    }

    public String getRecommendations() {
        return recommendations;
    }

    public LocalDateTime getLockedAt() {
        return lockedAt;
    }
}
