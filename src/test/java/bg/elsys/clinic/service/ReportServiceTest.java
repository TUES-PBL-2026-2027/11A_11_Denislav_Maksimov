package bg.elsys.clinic.service;

import bg.elsys.clinic.service.report.ManagementReport;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import bg.elsys.clinic.service.report.ReportPeriod;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The service works with any report, also one it has never heard of: no database is needed here. */
class ReportServiceTest {

    private static final ReportPeriod DAY = new ReportPeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1));

    /** A kind of report that exists only in this test. */
    private static final class PatientsWaiting implements ManagementReport {
        @Override
        public String key() {
            return "waiting";
        }

        @Override
        public String label() {
            return "Чакащи пациенти";
        }

        @Override
        public Report build(ReportPeriod period) {
            return new Report(label(), List.of("Брой"), List.of(List.of("3")));
        }
    }

    private final ReportService service = new ReportService(List.of(new PatientsWaiting()), List.of());

    @Test
    void newKindOfReportIsOfferedWithoutChangingTheService() {
        assertThat(service.kinds()).extracting(ManagementReport::label).containsExactly("Чакащи пациенти");
        assertThat(service.build("waiting", DAY).rows()).containsExactly(List.of("3"));
    }

    @Test
    void unknownReportAndFormatAreRefused() {
        Report report = service.build("waiting", DAY);

        assertThatThrownBy(() -> service.build("missing", DAY)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.export(report, ReportFormat.PDF)).isInstanceOf(IllegalArgumentException.class);
    }
}
