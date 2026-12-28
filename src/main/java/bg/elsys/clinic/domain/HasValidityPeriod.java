package bg.elsys.clinic.domain;

import java.time.LocalDate;

/**
 * A document that is valid between two dates. A referral does not have this, so it does not implement it.
 */
public interface HasValidityPeriod {

    LocalDate getValidFrom();

    LocalDate getValidTo();

    /** True from the first to the last day, both included. */
    default boolean isValidOn(LocalDate day) {
        return !day.isBefore(getValidFrom()) && !day.isAfter(getValidTo());
    }
}
