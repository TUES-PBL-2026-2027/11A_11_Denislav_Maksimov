package bg.elsys.clinic.infrastructure.documents;

import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.service.DocumentRenderer;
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
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;

/**
 * Prints a document as an A4 PDF: the title, the document's lines and a QR code that opens the
 * verification page. The font is DejaVu Sans, so Cyrillic text prints correctly on every system.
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

    @Override
    public byte[] render(MedicalDocument document, URI verificationUrl) {
        try {
            BaseFont regular = loadFont(REGULAR_FONT);
            BaseFont bold = loadFont(BOLD_FONT);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document pdf = new Document(PageSize.A4, MARGIN, MARGIN, MARGIN, MARGIN);
            PdfWriter.getInstance(pdf, output);
            pdf.open();
            pdf.add(new Paragraph(document.title(), new Font(bold, TITLE_SIZE)));
            pdf.add(new Paragraph(" "));
            for (String line : document.contentLines()) {
                pdf.add(new Paragraph(line, new Font(regular, BODY_SIZE)));
            }
            pdf.add(new Paragraph(" "));
            pdf.add(new Paragraph("Код за проверка: " + document.getVerificationCode(), new Font(regular, BODY_SIZE)));
            pdf.add(new Paragraph("Проверка: " + verificationUrl, new Font(regular, BODY_SIZE)));
            pdf.add(qrCode(verificationUrl.toString()));
            pdf.close();
            return output.toByteArray();
        } catch (DocumentException | IOException failure) {
            throw new IllegalStateException("Документът не можа да бъде създаден като PDF", failure);
        }
    }

    private static Image qrCode(String text) throws IOException, DocumentException {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, QR_SIZE_PX, QR_SIZE_PX);
            BufferedImage picture = MatrixToImageWriter.toBufferedImage(matrix);
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(picture, "png", png);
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
