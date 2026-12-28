package bg.elsys.clinic.service.report;

import bg.elsys.clinic.domain.DateFormats;
import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.InvoiceTotals;
import bg.elsys.clinic.repository.InvoiceRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Invoiced amounts per day; a storno invoice reduces the day it was issued on. */
@Component
@Order(3)
class RevenueReport implements ManagementReport {

    private final InvoiceRepository invoices;

    RevenueReport(InvoiceRepository invoices) {
        this.invoices = invoices;
    }

    @Override
    public String key() {
        return "revenue";
    }

    @Override
    public String label() {
        return "Приходи по дни";
    }

    @Override
    public Report build(ReportPeriod period) {
        Map<LocalDate, List<Invoice>> perDay = invoices.findIssuedBetween(period.start(), period.end()).stream()
                .collect(Collectors.groupingBy(invoice -> invoice.getIssuedAt().toLocalDate(), TreeMap::new,
                        Collectors.toList()));
        List<List<String>> rows = perDay.entrySet().stream()
                .map(day -> row(day.getKey(), InvoiceTotals.of(day.getValue())))
                .toList();
        return new Report(label() + " " + period.label(),
                List.of("Ден", "Общо", "Платено от пациенти", "Платено от НЗОК"), rows);
    }

    private static List<String> row(LocalDate day, InvoiceTotals totals) {
        return List.of(day.format(DateFormats.DATE), totals.total().toString(), totals.patientPart().toString(),
                totals.nhifPart().toString());
    }
}
