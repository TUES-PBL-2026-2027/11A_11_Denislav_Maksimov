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
import java.util.ArrayList;
import java.util.List;

/**
 * A document issued after a visit. It has a unique number and a verification code, so anyone can
 * check it on the verification page without seeing the diagnosis.
 *
 * <p>This is the Template Method pattern: {@link #contentLines()} fixes the order of the lines that
 * every document has, and each subclass supplies its kind and its own {@link #bodyLines()}.
 */
@Entity
@Table(name = "medical_document")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "dtype", length = 31)
public abstract class MedicalDocument extends BaseEntity {

    public static final String CLINIC_NAME = "Клиника";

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

    protected MedicalDocument(DocumentHeader header, String details, LocalDate validFrom, LocalDate validTo) {
        AppointmentStatus status = header.visit().getAppointment().getStatus();
        if (status != AppointmentStatus.COMPLETED && status != AppointmentStatus.CONFIRMED) {
            throw new DomainRuleViolation("Документ може да се издаде само след преглед");
        }
        this.visit = header.visit();
        this.number = header.number();
        this.verificationCode = header.verificationCode();
        this.issuedAt = header.issuedAt();
        this.details = Texts.optional(details);
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    /** The kind of this document. It gives the document its name and the start of its number. */
    public abstract DocumentType type();

    /** The document's name, printed as its heading. */
    public final String title() {
        return type().label();
    }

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

    public final LocalDate getValidFrom() {
        return validFrom;
    }

    public final LocalDate getValidTo() {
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
        return date.format(DateFormats.DATE);
    }
}
