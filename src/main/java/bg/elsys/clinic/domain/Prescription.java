package bg.elsys.clinic.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A prescription issued in a visit. It holds one or more medicines with dose and duration.
 */
@Entity
@Table(name = "prescription")
public class Prescription extends BaseEntity {

    static final int MAX_TIMES_PER_DAY = 12;
    static final int MAX_DURATION_DAYS = 365;

    @ManyToOne(optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @Column(nullable = false, unique = true, length = 40)
    private String number;

    @Column(name = "issued_on", nullable = false)
    private LocalDate issuedOn;

    @OneToMany(mappedBy = "prescription", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PrescriptionItem> items = new ArrayList<>();

    protected Prescription() {
    }

    public Prescription(Visit visit, String number, LocalDate issuedOn) {
        this.visit = Objects.requireNonNull(visit, "visit");
        this.number = Texts.required(number, "Номерът е задължителен");
        this.issuedOn = Objects.requireNonNull(issuedOn, "issuedOn");
    }

    public void addItem(Medicine medicine, String dose, int timesPerDay, int durationDays) {
        if (timesPerDay < 1 || timesPerDay > MAX_TIMES_PER_DAY) {
            throw new IllegalArgumentException("Приемите на ден трябва да са между 1 и " + MAX_TIMES_PER_DAY);
        }
        if (durationDays < 1 || durationDays > MAX_DURATION_DAYS) {
            throw new IllegalArgumentException("Продължителността трябва да е между 1 и " + MAX_DURATION_DAYS + " дни");
        }
        items.add(new PrescriptionItem(this, medicine, Texts.required(dose, "Дозата е задължителна"),
                timesPerDay, durationDays));
    }

    public Visit getVisit() {
        return visit;
    }

    public String getNumber() {
        return number;
    }

    public LocalDate getIssuedOn() {
        return issuedOn;
    }

    public List<PrescriptionItem> getItems() {
        return List.copyOf(items);
    }
}
