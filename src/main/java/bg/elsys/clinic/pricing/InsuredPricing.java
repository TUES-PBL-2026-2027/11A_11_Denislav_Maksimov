package bg.elsys.clinic.pricing;

import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Money;
import org.springframework.stereotype.Component;

/**
 * An insured patient: the NHIF pays the coverage percentage of the price, and the patient pays the rest.
 */
@Component
public class InsuredPricing implements PricingPolicy {

    @Override
    public InsuranceStatus status() {
        return InsuranceStatus.INSURED;
    }

    @Override
    public Quote quote(Money price, int nhifCoveragePct) {
        Money nhifPart = price.percent(nhifCoveragePct);
        return new Quote(price, price.minus(nhifPart), nhifPart);
    }
}
