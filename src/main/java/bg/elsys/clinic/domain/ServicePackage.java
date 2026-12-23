package bg.elsys.clinic.domain;

import jakarta.persistence.FetchType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A package: several single services sold together. It is priced as the sum of its parts.
 */
@Entity
@Table(name = "service_package")
public class ServicePackage extends BaseEntity implements ServiceItem {

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "service_package_item",
            joinColumns = @JoinColumn(name = "package_id"),
            inverseJoinColumns = @JoinColumn(name = "service_id"))
    private List<MedicalService> services = new ArrayList<>();

    protected ServicePackage() {
    }

    public ServicePackage(String code, String name, List<MedicalService> services) {
        if (services == null || services.isEmpty()) {
            throw new IllegalArgumentException("Пакетът трябва да съдържа поне една услуга");
        }
        this.code = Patient.requireText(code, "Кодът на пакета е задължителен");
        this.name = Patient.requireText(name, "Името на пакета е задължително");
        this.services = new ArrayList<>(services);
    }

    public String getCode() {
        return code;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<MedicalService> singleServices() {
        return List.copyOf(services);
    }

    @Override
    public int durationMinutes() {
        return services.stream().mapToInt(MedicalService::durationMinutes).sum();
    }

    @Override
    public Money priceOn(LocalDate date) {
        return services.stream()
                .map(service -> service.priceOn(date))
                .reduce(Money.ZERO, Money::plus);
    }
}
