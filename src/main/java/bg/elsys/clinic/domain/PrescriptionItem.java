package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * One medicine in a prescription, with its dose, how often to take it and for how long.
 */
@Entity
@Table(name = "prescription_item")
public class PrescriptionItem extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;

    @ManyToOne(optional = false)
    @JoinColumn(name = "medicine_id", nullable = false)
    private Medicine medicine;

    @Column(nullable = false, length = 100)
    private String dose;

    @Column(name = "times_per_day", nullable = false)
    private int timesPerDay;

    @Column(name = "duration_days", nullable = false)
    private int durationDays;

    protected PrescriptionItem() {
    }

    PrescriptionItem(Prescription prescription, Medicine medicine, String dose, int timesPerDay, int durationDays) {
        this.prescription = prescription;
        this.medicine = medicine;
        this.dose = dose;
        this.timesPerDay = timesPerDay;
        this.durationDays = durationDays;
    }

    /** True while the patient is still taking the medicine, counting from the day it was prescribed. */
    public boolean isTakenOn(LocalDate day) {
        return !day.isAfter(prescription.getIssuedOn().plusDays(durationDays - 1L));
    }

    public Medicine getMedicine() {
        return medicine;
    }

    public String getDose() {
        return dose;
    }

    public int getTimesPerDay() {
        return timesPerDay;
    }

    public int getDurationDays() {
        return durationDays;
    }
}
