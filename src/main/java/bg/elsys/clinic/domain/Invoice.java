package bg.elsys.clinic.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The bill for a visit. A correction is never an edit: a cancelling invoice (сторно) with negated
 * amounts points to the original, and both stay in the books.
 */
@Entity
@Table(name = "invoice")
public class Invoice extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @Column(nullable = false, unique = true, length = 40)
    private String number;

    @ManyToOne
    @JoinColumn(name = "storno_of_id")
    private Invoice stornoOf;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @Column(name = "total_cents", nullable = false)
    private long totalCents;

    @Column(name = "patient_part_cents", nullable = false)
    private long patientPartCents;

    @Column(name = "nhif_part_cents", nullable = false)
    private long nhifPartCents;

    @OneToMany(mappedBy = "invoice", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceLine> lines = new ArrayList<>();

    protected Invoice() {
    }

    public Invoice(Visit visit, String number, LocalDateTime issuedAt, Invoice stornoOf) {
        this.visit = Objects.requireNonNull(visit, "visit");
        this.number = Patient.requireText(number, "Номерът на фактурата е задължителен");
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt");
        this.stornoOf = stornoOf;
    }

    /** Adds a billed service. A storno invoice gets negated amounts, so its totals cancel the original. */
    public void addLine(MedicalService service, Money price, Money patientPart, Money nhifPart) {
        lines.add(new InvoiceLine(this, service, price, patientPart, nhifPart));
        totalCents += price.cents();
        patientPartCents += patientPart.cents();
        nhifPartCents += nhifPart.cents();
    }

    public boolean isStorno() {
        return stornoOf != null;
    }

    public Visit getVisit() {
        return visit;
    }

    public String getNumber() {
        return number;
    }

    public Invoice getStornoOf() {
        return stornoOf;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public Money getTotal() {
        return new Money(totalCents);
    }

    public Money getPatientPart() {
        return new Money(patientPartCents);
    }

    public Money getNhifPart() {
        return new Money(nhifPartCents);
    }

    public List<InvoiceLine> getLines() {
        return List.copyOf(lines);
    }
}
