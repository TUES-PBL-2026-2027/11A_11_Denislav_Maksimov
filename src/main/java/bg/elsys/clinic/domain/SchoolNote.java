package bg.elsys.clinic.domain;

import jakarta.persistence.Entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * A note for school or work that excuses an absence for a period.
 */
@Entity
public class SchoolNote extends MedicalDocument implements HasValidityPeriod {

    @Override
    public DocumentType type() {
        return DocumentType.SCHOOL_NOTE;
    }

    protected SchoolNote() {
    }

    SchoolNote(Visit visit, String number, String verificationCode, LocalDateTime issuedAt,
               String detail, LocalDate validFrom, LocalDate validTo) {
        super(visit, number, verificationCode, issuedAt, detail, validFrom, validTo);
        requirePeriod(validFrom, validTo);
    }

    @Override
    public String title() {
        return DocumentType.SCHOOL_NOTE.label();
    }

    @Override
    protected List<String> bodyLines() {
        return List.of("Отсъствие от " + formatDate(getValidFrom()) + " до " + formatDate(getValidTo()),
                details() == null ? "" : details());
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
