package bg.elsys.clinic.infrastructure.reports;

import bg.elsys.clinic.service.ReportExporter;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Writes a report as a PDF page with a table. The layout is plain, so it can be printed as it is.
 *
 * OpenPDF 2.4.1 marks the whole com.lowagie.text package as deprecated and ships no replacement,
 * so the deprecation is suppressed in this class.
 */
@Component
@SuppressWarnings("deprecation")
public class PdfReportExporter implements ReportExporter {

    private static final String FONT_RESOURCE = "fonts/DejaVuSans.ttf";
    private static final String BOLD_FONT_RESOURCE = "fonts/DejaVuSans-Bold.ttf";
    private static final float BODY_SIZE = 9f;
    private static final float TITLE_SIZE = 14f;

    @Override
    public ReportFormat format() {
        return ReportFormat.PDF;
    }

    @Override
    public byte[] export(Report report) {
        try {
            BaseFont regular = loadFont(FONT_RESOURCE);
            BaseFont bold = loadFont(BOLD_FONT_RESOURCE);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document pdf = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
            PdfWriter.getInstance(pdf, output);
            pdf.open();
            pdf.add(new Paragraph(report.title(), new Font(bold, TITLE_SIZE)));
            pdf.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(report.headers().size());
            table.setWidthPercentage(100);
            for (String header : report.headers()) {
                table.addCell(cell(header, new Font(bold, BODY_SIZE)));
            }
            Font bodyFont = new Font(regular, BODY_SIZE);
            for (List<String> row : report.rows()) {
                for (String value : row) {
                    table.addCell(cell(value, bodyFont));
                }
            }
            pdf.add(table);
            pdf.close();
            return output.toByteArray();
        } catch (DocumentException | IOException failure) {
            throw new IllegalStateException("PDF отчетът не можа да бъде създаден", failure);
        }
    }

    private static PdfPCell cell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Paragraph(text == null ? "" : text, font));
        cell.setPadding(4);
        return cell;
    }

    private static BaseFont loadFont(String resource) throws DocumentException, IOException {
        try (InputStream font = PdfReportExporter.class.getClassLoader().getResourceAsStream(resource)) {
            if (font == null) {
                throw new IllegalStateException("Липсва шрифтът " + resource);
            }
            return BaseFont.createFont(resource, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true,
                    font.readAllBytes(), null);
        }
    }
}
