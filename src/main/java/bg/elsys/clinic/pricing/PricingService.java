package bg.elsys.clinic.pricing;

import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.domain.MedicalService;
import bg.elsys.clinic.domain.ServiceItem;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Prices what a patient gets. It picks the policy for the patient's insurance and applies it to every
 * single service inside the item, so a package is split the same way as one service.
 */
@Component
public class PricingService {

    /** One billed service and how its price is split. */
    public record ServiceQuote(MedicalService service, Quote quote) {
    }

    private final Map<InsuranceStatus, PricingPolicy> policies = new EnumMap<>(InsuranceStatus.class);

    public PricingService(List<PricingPolicy> policies) {
        for (PricingPolicy policy : policies) {
            this.policies.put(policy.status(), policy);
        }
        for (InsuranceStatus status : InsuranceStatus.values()) {
            if (!this.policies.containsKey(status)) {
                throw new IllegalStateException("Няма политика за осигуряване: " + status);
            }
        }
    }

    public List<ServiceQuote> quote(InsuranceStatus status, ServiceItem item, LocalDate date) {
        PricingPolicy policy = policies.get(status);
        List<ServiceQuote> quotes = new ArrayList<>();
        for (MedicalService service : item.singleServices()) {
            Money price = service.priceOn(date);
            quotes.add(new ServiceQuote(service, policy.quote(price, service.getNhifCoveragePct())));
        }
        return List.copyOf(quotes);
    }
}
