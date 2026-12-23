package bg.elsys.clinic.pricing;

import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Money;

/**
 * How a price is split between the patient and the NHIF for one kind of insurance.
 *
 * <p>This is the Strategy pattern. Each insurance status has one policy, and the pricing service picks
 * it by status. A new kind of insurance is a new policy class.
 */
public interface PricingPolicy {

    InsuranceStatus status();

    Quote quote(Money price, int nhifCoveragePct);
}
