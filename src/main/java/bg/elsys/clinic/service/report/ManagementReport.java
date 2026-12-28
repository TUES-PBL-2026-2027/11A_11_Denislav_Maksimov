package bg.elsys.clinic.service.report;

/**
 * One kind of report for the management. Each kind is one implementation, so a new report is a new class:
 * the page finds it by itself.
 */
public interface ManagementReport {

    /** The short name in the address of the page and in the name of the exported file. */
    String key();

    /** Bulgarian text for the list of reports and for the title. */
    String label();

    Report build(ReportPeriod period);
}
