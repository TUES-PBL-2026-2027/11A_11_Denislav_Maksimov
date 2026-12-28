package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A booked time with a doctor. The status can only change along the moves that
 * {@link AppointmentStatus} allows, so a finished or cancelled appointment cannot be reopened.
 *
 * <p>The database also keeps {@code active_start}, a generated column that holds the start
 * only while the appointment is active. A unique index on it blocks two active bookings at
 * the same time, while a cancelled slot becomes free again.
 */
@Entity
@Table(name = "appointment")
public class Appointment extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Staff doctor;

    /** Set when a single service is booked; empty when a package is booked. */
    @ManyToOne
    @JoinColumn(name = "service_id")
    private MedicalService service;

    /** Set when a package is booked; empty when a single service is booked. */
    @ManyToOne
    @JoinColumn(name = "package_id")
    private ServicePackage servicePackage;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private LocalDateTime endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status;

    @Column(name = "active_start", insertable = false, updatable = false)
    private LocalDateTime activeStart;

    @Column(name = "reminded_at")
    private LocalDateTime remindedAt;

    protected Appointment() {
    }

    private Appointment(Patient patient, Staff doctor, ServiceItem item, LocalDateTime startsAt) {
        this.patient = Objects.requireNonNull(patient, "patient");
        this.doctor = Objects.requireNonNull(doctor, "doctor");
        Objects.requireNonNull(item, "item");
        this.service = item instanceof MedicalService single ? single : null;
        this.servicePackage = item instanceof ServicePackage several ? several : null;
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt");
        this.endsAt = startsAt.plusMinutes(item.durationMinutes());
        this.status = AppointmentStatus.BOOKED;
    }

    public static Appointment book(Patient patient, Staff doctor, ServiceItem item, LocalDateTime startsAt) {
        if (!doctor.isActive()) {
            throw new DomainRuleViolation("Лекарят не приема нови пациенти");
        }
        return new Appointment(patient, doctor, item, startsAt);
    }

    /** Moves the appointment to another start time; the length stays the same. */
    public void reschedule(LocalDateTime newStart) {
        requireActive("пренасрочен");
        this.startsAt = Objects.requireNonNull(newStart, "newStart");
        this.endsAt = newStart.plusMinutes(getService().durationMinutes());
        this.remindedAt = null;
    }

    public void confirm() {
        moveTo(AppointmentStatus.CONFIRMED);
    }

    public void complete() {
        moveTo(AppointmentStatus.COMPLETED);
    }

    public void cancel() {
        moveTo(AppointmentStatus.CANCELLED);
    }

    public void markNoShow() {
        moveTo(AppointmentStatus.NO_SHOW);
    }

    public boolean isReminded() {
        return remindedAt != null;
    }

    public void markReminded(LocalDateTime now) {
        this.remindedAt = now;
    }

    /** True when this appointment overlaps the period [start, end). */
    public boolean overlaps(LocalDateTime start, LocalDateTime end) {
        return status.isActive() && start.isBefore(endsAt) && end.isAfter(startsAt);
    }

    private void requireActive(String action) {
        if (!status.isActive()) {
            throw new DomainRuleViolation("Часът не може да бъде " + action + ", защото е " + status.label());
        }
    }

    private void moveTo(AppointmentStatus target) {
        if (!status.canMoveTo(target)) {
            throw new DomainRuleViolation("Часът не може да премине от „" + status.label()
                    + "“ към „" + target.label() + "“");
        }
        this.status = target;
    }

    public Patient getPatient() {
        return patient;
    }

    public Staff getDoctor() {
        return doctor;
    }

    /** What was booked: a single service or a package. Both are priced and timed the same way. */
    public ServiceItem getService() {
        return service != null ? service : servicePackage;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public AppointmentStatus getStatus() {
        return status;
    }
}
