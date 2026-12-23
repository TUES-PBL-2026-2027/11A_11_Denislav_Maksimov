package bg.elsys.clinic.pricing;

import bg.elsys.clinic.domain.Money;

/**
 * How one service's price is split. The patient part and the NHIF part always add up to the price.
 */
public record Quote(Money price, Money patientPart, Money nhifPart) {

    public Quote {
        if (!patientPart.plus(nhifPart).equals(price)) {
            throw new IllegalArgumentException("Частите трябва да са равни на цената");
        }
    }
}
