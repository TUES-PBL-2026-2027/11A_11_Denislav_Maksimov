package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * A document issued after a visit. It has a unique number and a verification code, so anyone can
 * check it on the verification page without seeing the diagnosis.
 *
 * <p>This is the Template Method pattern: {@link #contentLines()} fixes the order of the lines that
 * every document has, and each subclass supplies its own title and body through {@link #bodyLines()}.
 */
@Entity
@Table(name = "medical_document")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "dtype", length = 31)
public abstract class MedicalDocument extends BaseEntity {

    static final String CLINIC_NAME = "Клиника";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    @ManyToOne(optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @Column(nullable = false, unique = true, length = 40)
    private String number;

    @Column(name = "verification_code", nullable = false, unique = true, length = 32)
    private String verificationCode;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @Column(length = 500)
    private String details;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    protected MedicalDocument() {
    }

    protected MedicalDocument(Visit visit, String number, String verificationCode, LocalDateTime issuedAt,
                              String details, LocalDate validFrom, LocalDate validTo) {
        if (visit.getAppointment().getStatus() != AppointmentStatus.COMPLETED
                && visit.getAppointment().getStatus() != AppointmentStatus.CONFIRMED) {
            throw new DomainRuleViolation("Документ може да се издаде само след преглед");
        }
        this.visit = visit;
        this.number = number;
        this.verificationCode = verificationCode;
        this.issuedAt = issuedAt;
        this.details = details == null || details.isBlank() ? null : details.trim();
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    /** The kind of this document, used to pick its number prefix and its label. */
    public abstract DocumentType type();

    /** The document's name, printed as its heading. */
    public abstract String title();

    /** The lines that are specific to this kind of document. */
    protected abstract List<String> bodyLines();

    /** Template method: the common lines first, then the lines of the subclass. */
    public final List<String> contentLines() {
        List<String> lines = new ArrayList<>();
        lines.add(CLINIC_NAME);
        lines.add("Номер: " + number);
        lines.add("Пациент: " + visit.getAppointment().getPatient().fullName());
        lines.add("Издаден на: " + formatDate(issuedAt.toLocalDate()));
        lines.addAll(bodyLines());
        return List.copyOf(lines);
    }

    protected final String details() {
        return details;
    }

    public Visit getVisit() {
        return visit;
    }

    public String getNumber() {
        return number;
    }

    public String getVerificationCode() {
        return verificationCode;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public LocalDate getValidTo() {
        return validTo;
    }

    static void requirePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Документът трябва да има начална и крайна дата");
        }
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("Крайната дата не може да е преди началната");
        }
    }

    static String formatDate(LocalDate date) {
        return date.format(DATE_FORMAT);
    }
}
