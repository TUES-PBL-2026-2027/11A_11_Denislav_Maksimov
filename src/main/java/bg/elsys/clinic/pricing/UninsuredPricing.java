package bg.elsys.clinic.pricing;

import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Money;
import org.springframework.stereotype.Component;

/**
 * An uninsured patient pays the full price. The NHIF pays nothing.
 */
@Component
public class UninsuredPricing implements PricingPolicy {

    @Override
    public InsuranceStatus status() {
        return InsuranceStatus.UNINSURED;
    }

    @Override
    public Quote quote(Money price, int nhifCoveragePct) {
        return new Quote(price, price, Money.ZERO);
    }
}
