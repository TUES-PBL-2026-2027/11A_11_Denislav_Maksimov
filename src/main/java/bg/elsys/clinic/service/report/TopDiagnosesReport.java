package bg.elsys.clinic.service.report;

import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** The diagnoses that were made most often. */
@Component
@Order(2)
class TopDiagnosesReport implements ManagementReport {

    private static final int MAX_ROWS = 20;

    private final VisitRepository visits;

    TopDiagnosesReport(VisitRepository visits) {
        this.visits = visits;
    }

    @Override
    public String key() {
        return "diagnoses";
    }

    @Override
    public String label() {
        return "Най-чести диагнози";
    }

    @Override
    public Report build(ReportPeriod period) {
        Map<String, Long> counts = visits.findStartedBetween(period.start(), period.end()).stream()
                .map(Visit::getDiagnosis)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(diagnosis -> diagnosis.getCode() + " " + diagnosis.getName(),
                        Collectors.counting()));
        List<List<String>> rows = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_ROWS)
                .map(count -> List.of(count.getKey(), String.valueOf(count.getValue())))
                .toList();
        return new Report(label() + " " + period.label(), List.of("Диагноза (МКБ-10)", "Брой"), rows);
    }
}
