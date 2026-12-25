package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.repository.InvoiceRepository;
import bg.elsys.clinic.repository.VisitRepository;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Management reports. Each report is built as plain rows; the exporter for the chosen format writes them.
 */
@Service
public class ReportService {

    private final VisitRepository visits;
    private final InvoiceRepository invoices;
    private final Map<ReportFormat, ReportExporter> exporters;

    public ReportService(VisitRepository visits, InvoiceRepository invoices, List<ReportExporter> exporters) {
        this.visits = visits;
        this.invoices = invoices;
        this.exporters = new EnumMap<>(ReportFormat.class);
        for (ReportExporter exporter : exporters) {
            this.exporters.put(exporter.format(), exporter);
        }
    }

    @Transactional(readOnly = true)
    public Report visitsPerDoctor(LocalDate from, LocalDate to) {
        Map<String, Long> counts = startedBetween(from, to).stream()
                .collect(Collectors.groupingBy(v -> v.getAppointment().getDoctor().fullName(), TreeMap::new,
                        Collectors.counting()));
        List<List<String>> rows = counts.entrySet().stream()
                .map(e -> List.of(e.getKey(), String.valueOf(e.getValue())))
                .toList();
        return new Report("Визити по лекари " + from + " – " + to, List.of("Лекар", "Брой визити"), rows);
    }

    @Transactional(readOnly = true)
    public Report topDiagnoses(LocalDate from, LocalDate to, int limit) {
        Map<String, Long> counts = startedBetween(from, to).stream()
                .filter(v -> v.getDiagnosis() != null)
                .collect(Collectors.groupingBy(v -> v.getDiagnosis().getCode() + " " + v.getDiagnosis().getName(),
                        Collectors.counting()));
        List<List<String>> rows = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(e -> List.of(e.getKey(), String.valueOf(e.getValue())))
                .toList();
        return new Report("Най-чести диагнози " + from + " – " + to, List.of("Диагноза (МКБ-10)", "Брой"), rows);
    }

    /** Net invoiced amounts per day; storno invoices reduce the day they were issued. */
    @Transactional(readOnly = true)
    public Report revenue(LocalDate from, LocalDate to) {
        List<Invoice> issued = invoices.findIssuedBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        Map<LocalDate, Money[]> perDay = new TreeMap<>();
        for (Invoice invoice : issued) {
            Money[] sums = perDay.computeIfAbsent(invoice.getIssuedAt().toLocalDate(),
                    d -> new Money[]{Money.ZERO, Money.ZERO, Money.ZERO});
            sums[0] = sums[0].plus(invoice.getTotal());
            sums[1] = sums[1].plus(invoice.getPatientPart());
            sums[2] = sums[2].plus(invoice.getNhifPart());
        }
        List<List<String>> rows = perDay.entrySet().stream()
                .map(e -> List.of(e.getKey().toString(), e.getValue()[0].toString(),
                        e.getValue()[1].toString(), e.getValue()[2].toString()))
                .toList();
        return new Report("Приходи " + from + " – " + to,
                List.of("Ден", "Общо", "Платено от пациенти", "Платено от НЗОК"), rows);
    }

    public byte[] export(Report report, ReportFormat format) {
        ReportExporter exporter = exporters.get(format);
        if (exporter == null) {
            throw new IllegalArgumentException("Няма изнасяне във формат " + format);
        }
        return exporter.export(report);
    }

    private List<Visit> startedBetween(LocalDate from, LocalDate to) {
        return visits.findStartedBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }
}
