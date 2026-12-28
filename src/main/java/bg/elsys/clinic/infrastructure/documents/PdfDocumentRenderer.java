package bg.elsys.clinic.infrastructure.documents;

import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.infrastructure.pdf.PdfFonts;
import bg.elsys.clinic.service.DocumentRenderer;
import bg.elsys.clinic.service.PrintedForm;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Prints a document as an A4 PDF: the letterhead, the title, the document's lines and a QR code that opens the
 * verification page. Forms such as prescriptions are printed the same way, without the code.
 *
 * OpenPDF 2.4.1 marks the whole com.lowagie.text package as deprecated and ships no replacement,
 * so the deprecation is suppressed in this class.
 */
@Component
@SuppressWarnings("deprecation")
public class PdfDocumentRenderer implements DocumentRenderer {

    private static final int QR_SIZE_PX = 160;
    private static final float TITLE_SIZE = 18f;
    private static final float BODY_SIZE = 11f;
    private static final float MARGIN = 50f;
    private static final String EMPTY_LINE = " ";

    @Override
    public byte[] render(MedicalDocument document, URI verificationUrl) {
        try {
            Font body = PdfFonts.regular(BODY_SIZE);
            List<String> lines = document.contentLines();
            // the first line is the clinic's name, which is printed next to the logo
            return print(lines.get(0), document.title(), lines.subList(1, lines.size()), pdf -> {
                pdf.add(new Paragraph(EMPTY_LINE));
                pdf.add(new Paragraph("Код за проверка: " + document.getVerificationCode(), body));
                pdf.add(new Paragraph("Проверка: " + verificationUrl, body));
                pdf.add(qrCode(verificationUrl.toString()));
            });
        } catch (DocumentException | IOException failure) {
            throw new IllegalStateException("Документът не можа да бъде създаден като PDF", failure);
        }
    }

    @Override
    public byte[] render(PrintedForm form) {
        try {
            return print(MedicalDocument.CLINIC_NAME, form.title(), form.lines(), pdf -> { });
        } catch (DocumentException | IOException failure) {
            throw new IllegalStateException("Формата не можа да бъде създадена като PDF", failure);
        }
    }

    /** What a kind of document adds after its lines. */
    private interface Ending {
        void addTo(Document pdf) throws DocumentException, IOException;
    }

    private static byte[] print(String clinicName, String title, List<String> lines, Ending ending)
            throws DocumentException, IOException {
        Font body = PdfFonts.regular(BODY_SIZE);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4, MARGIN, MARGIN, MARGIN + PdfLetterhead.HEIGHT, MARGIN);
        PdfWriter writer = PdfWriter.getInstance(pdf, output);
        pdf.addTitle(title);
        pdf.open();
        new PdfLetterhead(writer.getDirectContent(), pdf, MARGIN).draw(clinicName);
        pdf.add(new Paragraph(title, PdfFonts.bold(TITLE_SIZE)));
        pdf.add(new Paragraph(EMPTY_LINE));
        for (String line : lines) {
            pdf.add(new Paragraph(line.isEmpty() ? EMPTY_LINE : line, body));
        }
        ending.addTo(pdf);
        pdf.close();
        return output.toByteArray();
    }

    private static Image qrCode(String text) throws IOException, DocumentException {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, QR_SIZE_PX, QR_SIZE_PX);
            BufferedImage picture = MatrixToImageWriter.toBufferedImage(matrix);
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(picture, "png", png);
            return Image.getInstance(png.toByteArray());
        } catch (WriterException failure) {
            throw new IllegalStateException("QR кодът не можа да бъде създаден", failure);
        }
    }
}
