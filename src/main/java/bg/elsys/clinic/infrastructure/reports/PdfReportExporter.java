package bg.elsys.clinic.infrastructure.reports;

import bg.elsys.clinic.infrastructure.pdf.PdfFonts;
import bg.elsys.clinic.service.ReportExporter;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Writes a report as a PDF page with a table. The layout is plain, so it can be printed as it is.
 *
 * OpenPDF 2.4.1 marks the whole com.lowagie.text package as deprecated and ships no replacement,
 * so the deprecation is suppressed in this class.
 */
@Component
@SuppressWarnings("deprecation")
public class PdfReportExporter implements ReportExporter {

    private static final float BODY_SIZE = 9f;
    private static final float TITLE_SIZE = 14f;
    private static final float MARGIN = 36f;
    private static final float CELL_PADDING = 4f;
    private static final float FULL_WIDTH_PERCENT = 100f;

    @Override
    public ReportFormat format() {
        return ReportFormat.PDF;
    }

    @Override
    public byte[] export(Report report) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document pdf = new Document(PageSize.A4.rotate(), MARGIN, MARGIN, MARGIN, MARGIN);
            PdfWriter.getInstance(pdf, output);
            pdf.open();
            pdf.add(new Paragraph(report.title(), PdfFonts.bold(TITLE_SIZE)));
            pdf.add(new Paragraph(" "));
            pdf.add(table(report));
            pdf.close();
            return output.toByteArray();
        } catch (DocumentException | IOException failure) {
            throw new IllegalStateException("PDF отчетът не можа да бъде създаден", failure);
        }
    }

    private static PdfPTable table(Report report) throws DocumentException, IOException {
        Font headerFont = PdfFonts.bold(BODY_SIZE);
        Font bodyFont = PdfFonts.regular(BODY_SIZE);
        PdfPTable table = new PdfPTable(report.headers().size());
        table.setWidthPercentage(FULL_WIDTH_PERCENT);
        report.headers().forEach(header -> table.addCell(cell(header, headerFont)));
        report.rows().forEach(row -> row.forEach(value -> table.addCell(cell(value, bodyFont))));
        return table;
    }

    private static PdfPCell cell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Paragraph(text, font));
        cell.setPadding(CELL_PADDING);
        return cell;
    }
}
