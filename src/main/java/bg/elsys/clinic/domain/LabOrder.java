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
 * A laboratory test ordered in a visit. The result is recorded once and locks the order.
 */
@Entity
@Table(name = "lab_order")
public class LabOrder extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @ManyToOne(optional = false)
    @JoinColumn(name = "test_type_id", nullable = false)
    private LabTestType testType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LabOrderStatus status;

    @Column(name = "ordered_at", nullable = false)
    private LocalDateTime orderedAt;

    protected LabOrder() {
    }

    public LabOrder(Visit visit, LabTestType testType, LocalDateTime orderedAt) {
        this.visit = Objects.requireNonNull(visit, "visit");
        this.testType = Objects.requireNonNull(testType, "testType");
        this.orderedAt = Objects.requireNonNull(orderedAt, "orderedAt");
        this.status = LabOrderStatus.ORDERED;
    }

    public void startTesting() {
        if (status != LabOrderStatus.ORDERED) {
            throw new DomainRuleViolation("Изследването вече е започнато или има резултат");
        }
        status = LabOrderStatus.IN_PROGRESS;
    }

    void markResultReady() {
        if (status == LabOrderStatus.RESULT_READY) {
            throw new DomainRuleViolation("Резултатът вече е въведен");
        }
        status = LabOrderStatus.RESULT_READY;
    }

    public Visit getVisit() {
        return visit;
    }

    public LabTestType getTestType() {
        return testType;
    }

    public LabOrderStatus getStatus() {
        return status;
    }

    public LocalDateTime getOrderedAt() {
        return orderedAt;
    }
}
