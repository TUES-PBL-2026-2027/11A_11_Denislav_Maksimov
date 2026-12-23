package bg.elsys.clinic.domain;

import jakarta.persistence.Entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * A sick leave (болничен) for a number of days, counted from the first day on.
 */
@Entity
public class SickLeave extends MedicalDocument implements HasValidityPeriod {

    @Override
    public DocumentType type() {
        return DocumentType.SICK_LEAVE;
    }

    static final int MAX_DAYS = 365;

    protected SickLeave() {
    }

    SickLeave(Visit visit, String number, String verificationCode, LocalDateTime issuedAt,
              LocalDate validFrom, LocalDate validTo) {
        super(visit, number, verificationCode, issuedAt, null, validFrom, validTo);
        requirePeriod(validFrom, validTo);
        long days = daysBetween(validFrom, validTo);
        if (days > MAX_DAYS) {
            throw new IllegalArgumentException("Болничният не може да е за повече от " + MAX_DAYS + " дни");
        }
    }

    /** The number of days of the leave, counting both the first and the last day. */
    public long days() {
        return daysBetween(getValidFrom(), getValidTo());
    }

    private static long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }

    @Override
    public String title() {
        return DocumentType.SICK_LEAVE.label();
    }

    @Override
    protected List<String> bodyLines() {
        return List.of("Временна неработоспособност: " + days() + " дни",
                "От " + formatDate(getValidFrom()) + " до " + formatDate(getValidTo()));
    }

    @Override
    public LocalDate validFrom() {
        return getValidFrom();
    }

    @Override
    public LocalDate validTo() {
        return getValidTo();
    }
}
