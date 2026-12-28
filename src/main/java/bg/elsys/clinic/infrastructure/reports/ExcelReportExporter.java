package bg.elsys.clinic.infrastructure.reports;

import bg.elsys.clinic.service.ReportExporter;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Writes a report as an Excel workbook: a bold header row, then one row per record.
 */
@Component
public class ExcelReportExporter implements ReportExporter {

    private static final String SHEET_NAME = "Отчет";
    private static final Pattern WHOLE_NUMBER = Pattern.compile("\\d{1,9}"); // up to nine digits always fit in an int

    @Override
    public ReportFormat format() {
        return ReportFormat.EXCEL;
    }

    @Override
    public byte[] export(Report report) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET_NAME);
            writeHeader(sheet.createRow(0), report.headers(), boldStyle(workbook));
            for (List<String> values : report.rows()) {
                writeRow(sheet.createRow(sheet.getLastRowNum() + 1), values);
            }
            for (int column = 0; column < report.headers().size(); column++) {
                sheet.autoSizeColumn(column);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException failure) {
            throw new UncheckedIOException("Excel файлът не можа да бъде създаден", failure);
        }
    }

    private static CellStyle boldStyle(Workbook workbook) {
        Font bold = workbook.createFont();
        bold.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(bold);
        return style;
    }

    private static void writeHeader(Row row, List<String> headers, CellStyle style) {
        for (int column = 0; column < headers.size(); column++) {
            Cell cell = row.createCell(column);
            cell.setCellValue(headers.get(column));
            cell.setCellStyle(style);
        }
    }

    private static void writeRow(Row row, List<String> values) {
        for (int column = 0; column < values.size(); column++) {
            writeValue(row.createCell(column), values.get(column));
        }
    }

    /** A whole number is written as a number, so that Excel can add up the column. */
    private static void writeValue(Cell cell, String value) {
        if (WHOLE_NUMBER.matcher(value).matches()) {
            cell.setCellValue(Integer.parseInt(value));
        } else {
            cell.setCellValue(value);
        }
    }
}
