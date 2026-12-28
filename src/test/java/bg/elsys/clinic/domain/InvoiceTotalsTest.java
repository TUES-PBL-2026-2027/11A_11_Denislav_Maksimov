package bg.elsys.clinic.domain;

import bg.elsys.clinic.SampleVisits;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceTotalsTest {

    @Test
    void addsEachPartSeparately() {
        InvoiceTotals totals = InvoiceTotals.of(List.of(invoice("40,00", "16,00", "24,00"),
                invoice("25,50", "25,50", "0,00")));

        assertThat(totals).isEqualTo(new InvoiceTotals(Money.ofEuros("65,50"), Money.ofEuros("41,50"),
                Money.ofEuros("24,00"), 2));
    }

    @Test
    void stornoCancelsItsInvoice() {
        Invoice original = invoice("40,00", "16,00", "24,00");
        Invoice storno = new Invoice(original.getVisit(), "STR-1", SampleVisits.START, original);
        storno.addLine(SampleVisits.CONSULTATION, new Money(-4000), new Money(-1600), new Money(-2400));

        assertThat(InvoiceTotals.of(List.of(original, storno)))
                .isEqualTo(new InvoiceTotals(Money.ZERO, Money.ZERO, Money.ZERO, 2));
    }

    @Test
    void noInvoicesMeanZero() {
        assertThat(InvoiceTotals.of(List.of()))
                .isEqualTo(new InvoiceTotals(Money.ZERO, Money.ZERO, Money.ZERO, 0));
    }

    private static Invoice invoice(String price, String patientPart, String nhifPart) {
        Invoice invoice = new Invoice(SampleVisits.open(), "INV-1", SampleVisits.START, null);
        invoice.addLine(SampleVisits.CONSULTATION, Money.ofEuros(price), Money.ofEuros(patientPart),
                Money.ofEuros(nhifPart));
        return invoice;
    }
}
