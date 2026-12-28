package bg.elsys.clinic.service.report;

import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** How many examinations each doctor has started. */
@Component
@Order(1)
class VisitsPerDoctorReport implements ManagementReport {

    private final VisitRepository visits;

    VisitsPerDoctorReport(VisitRepository visits) {
        this.visits = visits;
    }

    @Override
    public String key() {
        return "visits";
    }

    @Override
    public String label() {
        return "Визити по лекари";
    }

    @Override
    public Report build(ReportPeriod period) {
        Map<String, Long> counts = visits.findStartedBetween(period.start(), period.end()).stream()
                .collect(Collectors.groupingBy(visit -> visit.getAppointment().getDoctor().fullName(), TreeMap::new,
                        Collectors.counting()));
        List<List<String>> rows = counts.entrySet().stream()
                .map(count -> List.of(count.getKey(), String.valueOf(count.getValue())))
                .toList();
        return new Report(label() + " " + period.label(), List.of("Лекар", "Брой визити"), rows);
    }
}
