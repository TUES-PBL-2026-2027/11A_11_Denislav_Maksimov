package bg.elsys.clinic.infrastructure.documents;

import bg.elsys.clinic.infrastructure.pdf.PdfFonts;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.pdf.PdfContentByte;

import java.awt.Color;
import java.io.IOException;

/**
 * Draws the head of a printed page: the logo, the clinic's name beside it, a line below them.
 *
 * OpenPDF 2.4.1 marks the whole com.lowagie.text package as deprecated and ships no replacement,
 * so the deprecation is suppressed in this class.
 */
@SuppressWarnings("deprecation")
final class PdfLetterhead {

    /** The space the head takes above the text, in points. */
    static final float HEIGHT = 58f;

    private static final Color GREEN = new Color(0x1F, 0x6B, 0x4F);
    private static final float LOGO_SIZE = 34f;
    private static final float LOGO_CORNER = LOGO_SIZE * 0.22f;
    private static final float CROSS_WIDTH = LOGO_SIZE * 0.2f;
    private static final float CROSS_LENGTH = LOGO_SIZE * 0.6f;
    private static final float NAME_SIZE = 16f;
    private static final float NAME_GAP = 12f;
    private static final float NAME_DROP = NAME_SIZE * 0.35f; // puts the middle of the letters on the logo's middle
    private static final float LINE_GAP = 10f;
    private static final float LINE_WIDTH = 1f;

    private final PdfContentByte canvas;
    private final float left;
    private final float right;
    private final float bottom;

    /** @param margin the distance from the edge of the paper to the logo */
    PdfLetterhead(PdfContentByte canvas, Document page, float margin) {
        this.canvas = canvas;
        this.left = page.left();
        this.right = page.right();
        this.bottom = page.getPageSize().getHeight() - margin - LOGO_SIZE;
    }

    void draw(String clinicName) throws DocumentException, IOException {
        canvas.saveState();
        drawLogo();
        drawName(clinicName);
        drawLine();
        canvas.restoreState();
    }

    /** A white cross on a green square. */
    private void drawLogo() {
        float middleX = left + LOGO_SIZE / 2;
        float middleY = bottom + LOGO_SIZE / 2;
        canvas.setColorFill(GREEN);
        canvas.roundRectangle(left, bottom, LOGO_SIZE, LOGO_SIZE, LOGO_CORNER);
        canvas.fill();
        canvas.setColorFill(Color.WHITE);
        canvas.rectangle(middleX - CROSS_WIDTH / 2, middleY - CROSS_LENGTH / 2, CROSS_WIDTH, CROSS_LENGTH);
        canvas.rectangle(middleX - CROSS_LENGTH / 2, middleY - CROSS_WIDTH / 2, CROSS_LENGTH, CROSS_WIDTH);
        canvas.fill();
    }

    private void drawName(String clinicName) throws DocumentException, IOException {
        canvas.setColorFill(GREEN);
        canvas.beginText();
        canvas.setFontAndSize(PdfFonts.bold(NAME_SIZE).getBaseFont(), NAME_SIZE);
        canvas.setTextMatrix(left + LOGO_SIZE + NAME_GAP, bottom + LOGO_SIZE / 2 - NAME_DROP);
        canvas.showText(clinicName);
        canvas.endText();
    }

    private void drawLine() {
        canvas.setColorStroke(GREEN);
        canvas.setLineWidth(LINE_WIDTH);
        canvas.moveTo(left, bottom - LINE_GAP);
        canvas.lineTo(right, bottom - LINE_GAP);
        canvas.stroke();
    }
}
