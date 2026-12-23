package bg.elsys.clinic.domain;

import jakarta.persistence.Entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * A medical certificate for a stated purpose, valid for a period.
 */
@Entity
public class MedicalCertificate extends MedicalDocument implements HasValidityPeriod {

    @Override
    public DocumentType type() {
        return DocumentType.MEDICAL_CERTIFICATE;
    }

    protected MedicalCertificate() {
    }

    MedicalCertificate(Visit visit, String number, String verificationCode, LocalDateTime issuedAt,
                       String purpose, LocalDate validFrom, LocalDate validTo) {
        super(visit, number, verificationCode, issuedAt, Patient.requireText(purpose, "Посочете целта"),
                validFrom, validTo);
        requirePeriod(validFrom, validTo);
    }

    @Override
    public String title() {
        return DocumentType.MEDICAL_CERTIFICATE.label();
    }

    @Override
    protected List<String> bodyLines() {
        return List.of("Цел: " + details(),
                "Валиден от " + formatDate(getValidFrom()) + " до " + formatDate(getValidTo()));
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
