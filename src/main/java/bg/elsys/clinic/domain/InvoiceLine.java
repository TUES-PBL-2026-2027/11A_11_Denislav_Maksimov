package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * One billed service on an invoice, with the part paid by the patient and the part paid by the NHIF.
 */
@Entity
@Table(name = "invoice_line")
public class InvoiceLine extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @ManyToOne(optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private MedicalService service;

    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    @Column(name = "patient_part_cents", nullable = false)
    private long patientPartCents;

    @Column(name = "nhif_part_cents", nullable = false)
    private long nhifPartCents;

    protected InvoiceLine() {
    }

    InvoiceLine(Invoice invoice, MedicalService service, Money price, Money patientPart, Money nhifPart) {
        this.invoice = invoice;
        this.service = service;
        this.priceCents = price.cents();
        this.patientPartCents = patientPart.cents();
        this.nhifPartCents = nhifPart.cents();
    }

    public MedicalService getService() {
        return service;
    }

    public Money getPrice() {
        return new Money(priceCents);
    }

    public Money getPatientPart() {
        return new Money(patientPartCents);
    }

    public Money getNhifPart() {
        return new Money(nhifPartCents);
    }
}
