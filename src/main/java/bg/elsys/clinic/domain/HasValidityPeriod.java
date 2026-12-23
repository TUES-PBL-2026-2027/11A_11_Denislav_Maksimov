package bg.elsys.clinic.domain;

import java.time.LocalDate;

/**
 * A document that is valid between two dates. A referral does not have this, so it does not implement it.
 */
public interface HasValidityPeriod {

    LocalDate validFrom();

    LocalDate validTo();

    default boolean isValidOn(LocalDate day) {
        return !day.isBefore(validFrom()) && !day.isAfter(validTo());
    }
}
