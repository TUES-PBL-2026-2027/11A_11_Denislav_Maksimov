package bg.elsys.clinic.domain;

import java.util.Collection;

/**
 * The sums of several invoices. Storno invoices have negative amounts, so a cancelled invoice adds up to zero.
 *
 * @param invoices how many invoices were added up
 */
public record InvoiceTotals(Money total, Money patientPart, Money nhifPart, int invoices) {

    public static InvoiceTotals of(Collection<Invoice> invoices) {
        Money total = Money.ZERO;
        Money patientPart = Money.ZERO;
        Money nhifPart = Money.ZERO;
        for (Invoice invoice : invoices) {
            total = total.plus(invoice.getTotal());
            patientPart = patientPart.plus(invoice.getPatientPart());
            nhifPart = nhifPart.plus(invoice.getNhifPart());
        }
        return new InvoiceTotals(total, patientPart, nhifPart, invoices.size());
    }
}
