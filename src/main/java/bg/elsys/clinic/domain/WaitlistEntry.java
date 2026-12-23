package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A patient who wants an earlier appointment with a doctor. When a slot is freed, the patient is told.
 */
@Entity
@Table(name = "waitlist_entry")
public class WaitlistEntry extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Staff doctor;

    @Column(name = "desired_date", nullable = false)
    private LocalDate desiredDate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "notified_at")
    private LocalDateTime notifiedAt;

    protected WaitlistEntry() {
    }

    public WaitlistEntry(Patient patient, Staff doctor, LocalDate desiredDate, LocalDateTime createdAt) {
        this.patient = patient;
        this.doctor = doctor;
        this.desiredDate = desiredDate;
        this.createdAt = createdAt;
    }

    public void markNotified(LocalDateTime now) {
        this.notifiedAt = now;
    }

    public Patient getPatient() {
        return patient;
    }

    public Staff getDoctor() {
        return doctor;
    }

    public LocalDate getDesiredDate() {
        return desiredDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isNotified() {
        return notifiedAt != null;
    }
}
