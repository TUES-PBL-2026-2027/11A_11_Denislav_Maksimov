package bg.elsys.clinic.service;

import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;

/**
 * Writes a report in one file format. Each format is one implementation, so adding a format does not
 * change the report service.
 */
public interface ReportExporter {

    ReportFormat format();

    byte[] export(Report report);
}
