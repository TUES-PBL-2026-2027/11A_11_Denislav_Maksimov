package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * A kind of laboratory test, with its unit and the reference range for a healthy result.
 */
@Entity
@Table(name = "lab_test_type")
public class LabTestType extends BaseEntity {

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(name = "ref_min", precision = 10, scale = 3)
    private BigDecimal refMin;

    @Column(name = "ref_max", precision = 10, scale = 3)
    private BigDecimal refMax;

    protected LabTestType() {
    }

    public LabTestType(String code, String name, String unit, BigDecimal refMin, BigDecimal refMax) {
        if (refMin != null && refMax != null && refMax.compareTo(refMin) < 0) {
            throw new IllegalArgumentException("Горната граница трябва да е по-голяма от долната");
        }
        this.code = Patient.requireText(code, "Кодът на теста е задължителен");
        this.name = Patient.requireText(name, "Името на теста е задължително");
        this.unit = Patient.requireText(unit, "Мерната единица е задължителна");
        this.refMin = refMin;
        this.refMax = refMax;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getRefMin() {
        return refMin;
    }

    public BigDecimal getRefMax() {
        return refMax;
    }

    /** True when the value is outside the reference range. A missing bound means no limit on that side. */
    public boolean isOutOfRange(BigDecimal value) {
        boolean belowMin = refMin != null && value.compareTo(refMin) < 0;
        boolean aboveMax = refMax != null && value.compareTo(refMax) > 0;
        return belowMin || aboveMax;
    }
}
