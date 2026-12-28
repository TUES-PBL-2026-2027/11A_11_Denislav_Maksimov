package bg.elsys.clinic.service;

import bg.elsys.clinic.service.report.ManagementReport;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import bg.elsys.clinic.service.report.ReportPeriod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Offers the management reports. The kinds of reports and the file formats come from Spring as lists,
 * so neither a new report nor a new format changes this class.
 */
@Service
public class ReportService {

    private final List<ManagementReport> kinds;
    private final List<ReportExporter> exporters;

    public ReportService(List<ManagementReport> kinds, List<ReportExporter> exporters) {
        this.kinds = List.copyOf(kinds);
        this.exporters = List.copyOf(exporters);
    }

    /** Every kind of report, in the order of the list on the page. */
    public List<ManagementReport> kinds() {
        return kinds;
    }

    /** @param key the {@link ManagementReport#key()} of the wanted report */
    @Transactional(readOnly = true)
    public Report build(String key, ReportPeriod period) {
        return kinds.stream()
                .filter(kind -> kind.key().equals(key))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Непознат отчет: " + key))
                .build(period);
    }

    public byte[] export(Report report, ReportFormat format) {
        return exporters.stream()
                .filter(exporter -> exporter.format() == format)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Няма изнасяне във формат " + format.label()))
                .export(report);
    }
}
