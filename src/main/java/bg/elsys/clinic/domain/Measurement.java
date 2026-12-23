package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One set of measurements: weight, height, temperature, pulse and blood pressure.
 * Each value is optional, and the values that are given must be in a human range.
 */
@Entity
@Table(name = "measurement")
public class Measurement extends BaseEntity {

    static final BigDecimal MIN_WEIGHT_KG = BigDecimal.valueOf(1);
    static final BigDecimal MAX_WEIGHT_KG = BigDecimal.valueOf(400);
    static final int MIN_HEIGHT_CM = 30;
    static final int MAX_HEIGHT_CM = 260;
    static final BigDecimal MIN_TEMPERATURE_C = BigDecimal.valueOf(30);
    static final BigDecimal MAX_TEMPERATURE_C = BigDecimal.valueOf(45);
    static final int MIN_PULSE = 20;
    static final int MAX_PULSE = 250;
    static final int MIN_SYSTOLIC = 50;
    static final int MAX_SYSTOLIC = 260;
    static final int MIN_DIASTOLIC = 30;
    static final int MAX_DIASTOLIC = 160;

    @ManyToOne(optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne
    @JoinColumn(name = "visit_id")
    private Visit visit;

    @Column(name = "measured_at", nullable = false)
    private LocalDateTime measuredAt;

    @Column(name = "weight_kg", precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "height_cm")
    private Integer heightCm;

    @Column(name = "temperature_c", precision = 4, scale = 1)
    private BigDecimal temperatureC;

    private Integer pulse;

    private Integer systolic;

    private Integer diastolic;

    protected Measurement() {
    }

    public Measurement(Patient patient, Visit visit, LocalDateTime measuredAt, BigDecimal weightKg,
                       Integer heightCm, BigDecimal temperatureC, Integer pulse,
                       Integer systolic, Integer diastolic) {
        requireBetween(weightKg, MIN_WEIGHT_KG, MAX_WEIGHT_KG, "Теглото");
        requireBetween(temperatureC, MIN_TEMPERATURE_C, MAX_TEMPERATURE_C, "Температурата");
        requireBetween(heightCm, MIN_HEIGHT_CM, MAX_HEIGHT_CM, "Ръстът");
        requireBetween(pulse, MIN_PULSE, MAX_PULSE, "Пулсът");
        requireBetween(systolic, MIN_SYSTOLIC, MAX_SYSTOLIC, "Систоличното налягане");
        requireBetween(diastolic, MIN_DIASTOLIC, MAX_DIASTOLIC, "Диастоличното налягане");
        if (weightKg == null && heightCm == null && temperatureC == null && pulse == null
                && systolic == null && diastolic == null) {
            throw new IllegalArgumentException("Попълнете поне едно измерване");
        }
        this.patient = patient;
        this.visit = visit;
        this.measuredAt = measuredAt;
        this.weightKg = weightKg;
        this.heightCm = heightCm;
        this.temperatureC = temperatureC;
        this.pulse = pulse;
        this.systolic = systolic;
        this.diastolic = diastolic;
    }

    private static void requireBetween(BigDecimal value, BigDecimal min, BigDecimal max, String name) {
        if (value != null && (value.compareTo(min) < 0 || value.compareTo(max) > 0)) {
            throw new IllegalArgumentException(name + " е извън допустимите стойности");
        }
    }

    private static void requireBetween(Integer value, int min, int max, String name) {
        if (value != null && (value < min || value > max)) {
            throw new IllegalArgumentException(name + " е извън допустимите стойности");
        }
    }

    public Patient getPatient() {
        return patient;
    }

    public LocalDateTime getMeasuredAt() {
        return measuredAt;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public Integer getHeightCm() {
        return heightCm;
    }

    public BigDecimal getTemperatureC() {
        return temperatureC;
    }

    public Integer getPulse() {
        return pulse;
    }

    public Integer getSystolic() {
        return systolic;
    }

    public Integer getDiastolic() {
        return diastolic;
    }
}
