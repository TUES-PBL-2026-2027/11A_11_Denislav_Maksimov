package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.Objects;

/**
 * The price of a service from a given day on. Old prices are kept, so past invoices stay correct.
 */
@Entity
@Table(name = "service_price")
public class ServicePrice extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private MedicalService service;

    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    protected ServicePrice() {
    }

    ServicePrice(MedicalService service, Money price, LocalDate validFrom) {
        if (price.isNegative()) {
            throw new IllegalArgumentException("Цената не може да е отрицателна");
        }
        this.service = service;
        this.priceCents = price.cents();
        this.validFrom = Objects.requireNonNull(validFrom, "validFrom");
    }

    public Money price() {
        return new Money(priceCents);
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }
}
