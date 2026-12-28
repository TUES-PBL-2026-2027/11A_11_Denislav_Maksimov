package bg.elsys.clinic.service.report;

/** The file formats a report can be exported to. */
public enum ReportFormat {
    EXCEL("Excel (.xlsx)", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PDF("PDF", "pdf", "application/pdf");

    private final String label;
    private final String extension;
    private final String contentType;

    ReportFormat(String label, String extension, String contentType) {
        this.label = label;
        this.extension = extension;
        this.contentType = contentType;
    }

    /** Text for the link on the page. */
    public String label() {
        return label;
    }

    public String extension() {
        return extension;
    }

    public String contentType() {
        return contentType;
    }
}
