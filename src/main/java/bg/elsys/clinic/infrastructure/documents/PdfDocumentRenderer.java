package bg.elsys.clinic.infrastructure.documents;

import bg.elsys.clinic.domain.MedicalDocument;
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
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Prints a document as an A4 PDF: the clinic's logo, the title, the document's lines and a QR code that
 * opens the verification page. Forms such as prescriptions are printed the same way, without the code. The font is DejaVu Sans, so Cyrillic text prints correctly on every system.
 *
 * OpenPDF 2.4.1 marks the whole com.lowagie.text package as deprecated and ships no replacement,
 * so the deprecation is suppressed in this class.
 */
@Component
@SuppressWarnings("deprecation")
public class PdfDocumentRenderer implements DocumentRenderer {

    private static final String REGULAR_FONT = "fonts/DejaVuSans.ttf";
    private static final String BOLD_FONT = "fonts/DejaVuSans-Bold.ttf";
    private static final int QR_SIZE_PX = 160;
    private static final float TITLE_SIZE = 18f;
    private static final float BODY_SIZE = 11f;
    private static final float MARGIN = 50f;
    private static final float LOGO_SIZE = 34f;
    private static final float NAME_SIZE = 16f;
    private static final Color GREEN = new Color(0x1F, 0x6B, 0x4F);
    private static final String CLINIC_NAME = "Клиника";

    @Override
    public byte[] render(MedicalDocument document, URI verificationUrl) {
        try {
            Font body = new Font(loadFont(REGULAR_FONT), BODY_SIZE);
            List<String> lines = document.contentLines();
            // the first line is the clinic's name, which is printed next to the logo
            return print(lines.get(0), document.title(), lines.subList(1, lines.size()), pdf -> {
                pdf.add(new Paragraph(" "));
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
            return print(CLINIC_NAME, form.title(), form.lines(), pdf -> { });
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
        BaseFont regular = loadFont(REGULAR_FONT);
        BaseFont bold = loadFont(BOLD_FONT);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4, MARGIN, MARGIN, MARGIN + LOGO_SIZE + 24f, MARGIN);
        PdfWriter writer = PdfWriter.getInstance(pdf, output);
        pdf.addTitle(title);
        pdf.open();
        drawHeader(writer.getDirectContent(), pdf, clinicName, bold);
        pdf.add(new Paragraph(title, new Font(bold, TITLE_SIZE)));
        pdf.add(new Paragraph(" "));
        for (String line : lines) {
            pdf.add(new Paragraph(line.isEmpty() ? " " : line, new Font(regular, BODY_SIZE)));
        }
        ending.addTo(pdf);
        pdf.close();
        return output.toByteArray();
    }

    /** The logo, a white cross on a green square, with the clinic's name beside it and a line below. */
    private static void drawHeader(PdfContentByte canvas, Document pdf, String clinicName, BaseFont bold) {
        float left = pdf.left();
        float bottom = pdf.getPageSize().getHeight() - MARGIN - LOGO_SIZE;
        float arm = LOGO_SIZE * 0.2f;
        float length = LOGO_SIZE * 0.6f;
        float middle = LOGO_SIZE / 2;
        canvas.saveState();
        canvas.setColorFill(GREEN);
        canvas.roundRectangle(left, bottom, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE * 0.22f);
        canvas.fill();
        canvas.setColorFill(Color.WHITE);
        canvas.rectangle(left + middle - arm / 2, bottom + middle - length / 2, arm, length);
        canvas.rectangle(left + middle - length / 2, bottom + middle - arm / 2, length, arm);
        canvas.fill();
        canvas.setColorFill(GREEN);
        canvas.beginText();
        canvas.setFontAndSize(bold, NAME_SIZE);
        canvas.setTextMatrix(left + LOGO_SIZE + 12f, bottom + middle - NAME_SIZE * 0.35f);
        canvas.showText(clinicName);
        canvas.endText();
        canvas.setColorStroke(GREEN);
        canvas.setLineWidth(1f);
        canvas.moveTo(left, bottom - 10f);
        canvas.lineTo(pdf.right(), bottom - 10f);
        canvas.stroke();
        canvas.restoreState();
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

    private static BaseFont loadFont(String resource) throws DocumentException, IOException {
        try (InputStream font = PdfDocumentRenderer.class.getClassLoader().getResourceAsStream(resource)) {
            if (font == null) {
                throw new IllegalStateException("Липсва шрифтът " + resource);
            }
            byte[] bytes = font.readAllBytes();
            return BaseFont.createFont(resource, BaseFont.IDENTITY_H, BaseFont.EMBEDDED,
                    true, bytes, null);
        }
    }
}
