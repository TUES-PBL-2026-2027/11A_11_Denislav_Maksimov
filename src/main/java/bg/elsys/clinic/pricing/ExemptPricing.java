package bg.elsys.clinic.pricing;

import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Money;
import org.springframework.stereotype.Component;

/**
 * An exempt patient pays nothing. The whole price is covered by the NHIF.
 */
@Component
public class ExemptPricing implements PricingPolicy {

    @Override
    public InsuranceStatus status() {
        return InsuranceStatus.EXEMPT;
    }

    @Override
    public Quote quote(Money price, int nhifCoveragePct) {
        return new Quote(price, Money.ZERO, price);
    }
}
