package bg.elsys.clinic.service.report;

import java.util.List;

/**
 * A report as a title, a header row and data rows. Every exporter reads the same plain structure.
 *
 * @param title   the heading shown above the table
 * @param headers the column names
 * @param rows    one list of values per row, in the same order as the headers
 */
public record Report(String title, List<String> headers, List<List<String>> rows) {

    public Report {
        if (headers.isEmpty()) {
            throw new IllegalArgumentException("Отчетът трябва да има поне една колона");
        }
        rows = rows.stream().map(List::copyOf).toList();
        headers = List.copyOf(headers);
    }
}
