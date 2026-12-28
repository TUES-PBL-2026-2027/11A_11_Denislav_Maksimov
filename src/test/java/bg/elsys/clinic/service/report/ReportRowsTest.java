package bg.elsys.clinic.service.report;

import bg.elsys.clinic.SampleVisits;
import bg.elsys.clinic.domain.Icd10Code;
import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.InvoiceRepository;
import bg.elsys.clinic.repository.VisitRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportRowsTest {

    private static final LocalDateTime START = SampleVisits.START;
    private static final ReportPeriod PERIOD = new ReportPeriod(START.toLocalDate(), START.toLocalDate().plusDays(1));

    private final VisitRepository visits = mock(VisitRepository.class);
    private final InvoiceRepository invoices = mock(InvoiceRepository.class);

    @Test
    void mostFrequentDiagnosisIsFirstAndEqualOnesAreByCode() {
        visitsAre(visit("R51"), visit("J06"), visit("I10"), visit("R51"), visit(null));

        assertThat(new TopDiagnosesReport(visits).build(PERIOD).rows())
                .containsExactly(List.of("R51 име", "2"), List.of("I10 име", "1"), List.of("J06 име", "1"));
    }

    @Test
    void onlyTheTwentyMostFrequentDiagnosesAreShown() {
        List<Visit> many = new ArrayList<>();
        for (int number = 10; number < 35; number++) {
            many.add(visit("A" + number));
        }
        visitsAre(many.toArray(Visit[]::new));

        assertThat(new TopDiagnosesReport(visits).build(PERIOD).rows()).hasSize(20);
    }

    @Test
    void revenueIsAddedUpPerDayAndStornoReducesItsDay() {
        when(invoices.findIssuedBetween(PERIOD.start(), PERIOD.end())).thenReturn(List.of(
                invoice(START, 4000, 1600, 2400), invoice(START.plusHours(1), 1000, 1000, 0),
                invoice(START.plusDays(1), -4000, -1600, -2400)));

        assertThat(new RevenueReport(invoices).build(PERIOD).rows()).containsExactly(
                List.of("03.12.2026", "50,00 €", "26,00 €", "24,00 €"),
                List.of("04.12.2026", "-40,00 €", "-16,00 €", "-24,00 €"));
    }

    @Test
    void emptyPeriodGivesAReportWithoutRows() {
        assertThat(new RevenueReport(invoices).build(PERIOD).rows()).isEmpty();
        assertThat(new VisitsPerDoctorReport(visits).build(PERIOD).rows()).isEmpty();
    }

    private void visitsAre(Visit... all) {
        when(visits.findStartedBetween(PERIOD.start(), PERIOD.end())).thenReturn(List.of(all));
    }

    private static Visit visit(String code) {
        Visit visit = SampleVisits.open();
        visit.updateExamination(null, code == null ? null : new Icd10Code(code, "име"), null, null);
        return visit;
    }

    private static Invoice invoice(LocalDateTime issuedAt, long total, long patientPart, long nhifPart) {
        Invoice invoice = new Invoice(SampleVisits.open(), "INV", issuedAt, null);
        invoice.addLine(SampleVisits.CONSULTATION, new Money(total), new Money(patientPart), new Money(nhifPart));
        return invoice;
    }
}
