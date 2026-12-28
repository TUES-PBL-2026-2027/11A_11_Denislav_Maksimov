package bg.elsys.clinic.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A single medical service, such as a consultation, with its length and NHIF coverage.
 */
@Entity
@Table(name = "service")
public class MedicalService extends BaseEntity implements ServiceItem {

    static final int MAX_COVERAGE_PERCENT = 100;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "duration_min", nullable = false)
    private int durationMin;

    @Column(name = "nhif_coverage_pct", nullable = false)
    private int nhifCoveragePct;

    @OneToMany(mappedBy = "service", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("validFrom DESC")
    private List<ServicePrice> prices = new ArrayList<>();

    protected MedicalService() {
    }

    public MedicalService(String code, String name, int durationMin, int nhifCoveragePct) {
        if (durationMin <= 0) {
            throw new IllegalArgumentException("Продължителността трябва да е положителна");
        }
        if (nhifCoveragePct < 0 || nhifCoveragePct > MAX_COVERAGE_PERCENT) {
            throw new IllegalArgumentException("Покритието трябва да е между 0 и "
                    + MAX_COVERAGE_PERCENT + " процента");
        }
        this.code = Texts.required(code, "Кодът на услугата е задължителен");
        this.name = Texts.required(name, "Името на услугата е задължително");
        this.durationMin = durationMin;
        this.nhifCoveragePct = nhifCoveragePct;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public int durationMinutes() {
        return durationMin;
    }

    public int getNhifCoveragePct() {
        return nhifCoveragePct;
    }

    @Override
    public List<MedicalService> singleServices() {
        return List.of(this);
    }

    /**
     * Adds a price that takes effect on the given day. The newest price that has started is the current one.
     * A second price for the same day corrects the first; issued invoices keep their own amounts.
     */
    public void addPrice(Money price, LocalDate validFrom) {
        prices.removeIf(existing -> existing.getValidFrom().equals(validFrom));
        prices.add(new ServicePrice(this, price, validFrom));
    }

    /** False for a new service whose first price starts later. */
    public boolean hasPriceOn(LocalDate date) {
        return prices.stream().anyMatch(price -> !price.getValidFrom().isAfter(date));
    }

    @Override
    public Money priceOn(LocalDate date) {
        return prices.stream()
                .filter(price -> !price.getValidFrom().isAfter(date))
                .max(Comparator.comparing(ServicePrice::getValidFrom))
                .map(ServicePrice::price)
                .orElseThrow(() -> new DomainRuleViolation("Няма цена за услугата „" + name + "“ към тази дата"));
    }
}
