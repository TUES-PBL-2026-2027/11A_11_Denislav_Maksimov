package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * A period when a doctor cannot see patients, such as leave. Nothing can be booked in it.
 */
@Entity
@Table(name = "unavailability")
public class Unavailability extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "staff_id", nullable = false)
    private Staff staff;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private LocalDateTime endsAt;

    @Column(length = 200)
    private String reason;

    protected Unavailability() {
    }

    public Unavailability(Staff staff, LocalDateTime startsAt, LocalDateTime endsAt, String reason) {
        if (!endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("Краят на отсъствието трябва да е след началото");
        }
        this.staff = staff;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.reason = reason == null || reason.isBlank() ? null : reason.trim();
    }

    public Staff getStaff() {
        return staff;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public String getReason() {
        return reason;
    }

    /** True when the given period overlaps this absence. */
    public boolean overlaps(LocalDateTime start, LocalDateTime end) {
        return start.isBefore(endsAt) && end.isAfter(startsAt);
    }
}
