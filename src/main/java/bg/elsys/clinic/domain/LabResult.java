package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * The result of a laboratory order. It is flagged when the value is outside the reference range.
 */
@Entity
@Table(name = "lab_result")
public class LabResult extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "lab_order_id", nullable = false, unique = true)
    private LabOrder labOrder;

    @Column(name = "result_value", nullable = false, precision = 10, scale = 3)
    private BigDecimal value;

    @Column(name = "out_of_range", nullable = false)
    private boolean outOfRange;

    @Column(name = "entered_at", nullable = false)
    private LocalDateTime enteredAt;

    protected LabResult() {
    }

    private LabResult(LabOrder labOrder, BigDecimal value, LocalDateTime enteredAt) {
        this.labOrder = labOrder;
        this.value = value;
        this.outOfRange = labOrder.getTestType().isOutOfRange(value);
        this.enteredAt = enteredAt;
    }

    public static LabResult record(LabOrder order, BigDecimal value, LocalDateTime enteredAt) {
        Objects.requireNonNull(value, "value");
        if (value.signum() < 0) {
            throw new IllegalArgumentException("Стойността не може да е отрицателна");
        }
        order.markResultReady();
        return new LabResult(order, value, enteredAt);
    }

    public LabOrder getLabOrder() {
        return labOrder;
    }

    public BigDecimal getValue() {
        return value;
    }

    public boolean isOutOfRange() {
        return outOfRange;
    }

    public LocalDateTime getEnteredAt() {
        return enteredAt;
    }
}
