package bg.elsys.clinic.service.report;

import bg.elsys.clinic.domain.DateFormats;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * The days a report covers, from the first to the last one, both included.
 */
public record ReportPeriod(LocalDate from, LocalDate to) {

    private static final int MAX_YEARS = 5;

    public ReportPeriod {
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("Крайната дата не може да е преди началната");
        }
        if (from.plusYears(MAX_YEARS).isBefore(to)) {
            throw new IllegalArgumentException("Периодът може да е най-много " + MAX_YEARS + " години");
        }
    }

    /** The chosen days. A missing first day means the start of this month, a missing last day means today. */
    public static ReportPeriod orThisMonth(LocalDate from, LocalDate to, LocalDate today) {
        return new ReportPeriod(from != null ? from : today.withDayOfMonth(1), to != null ? to : today);
    }

    /** The first moment of the period. */
    public LocalDateTime start() {
        return from.atStartOfDay();
    }

    /** The first moment after the period. */
    public LocalDateTime end() {
        return to.plusDays(1).atStartOfDay();
    }

    public String label() {
        return from.format(DateFormats.DATE) + " – " + to.format(DateFormats.DATE);
    }
}
