package bg.elsys.clinic.infrastructure.reports;

import bg.elsys.clinic.service.ReportExporter;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Writes a report as an Excel workbook: a bold header row, then one row per record.
 */
@Component
public class ExcelReportExporter implements ReportExporter {

    private static final String SHEET_NAME = "Отчет";

    @Override
    public ReportFormat format() {
        return ReportFormat.EXCEL;
    }

    @Override
    public byte[] export(Report report) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet(SHEET_NAME);
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(boldFont);

            Row header = sheet.createRow(0);
            List<String> headers = report.headers();
            for (int column = 0; column < headers.size(); column++) {
                var cell = header.createCell(column);
                cell.setCellValue(headers.get(column));
                cell.setCellStyle(headerStyle);
            }
            List<List<String>> rows = report.rows();
            for (int index = 0; index < rows.size(); index++) {
                Row row = sheet.createRow(index + 1);
                List<String> values = rows.get(index);
                for (int column = 0; column < values.size(); column++) {
                    String value = values.get(column);
                    if (value.matches("\\d{1,9}")) {
                        row.createCell(column).setCellValue(Integer.parseInt(value)); // a number Excel can sum
                    } else {
                        row.createCell(column).setCellValue(value);
                    }
                }
            }
            for (int column = 0; column < headers.size(); column++) {
                sheet.autoSizeColumn(column);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException failure) {
            throw new UncheckedIOException("Excel файлът не можа да бъде създаден", failure);
        }
    }
}
