package bg.elsys.clinic.infrastructure.pdf;

import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.BaseFont;

import java.io.IOException;
import java.io.InputStream;

/**
 * The fonts of every PDF. DejaVu Sans comes with the program, so Cyrillic text prints correctly on every system.
 *
 * OpenPDF 2.4.1 marks the whole com.lowagie.text package as deprecated and ships no replacement,
 * so the deprecation is suppressed in this class.
 */
@SuppressWarnings("deprecation")
public final class PdfFonts {

    private static final String REGULAR = "fonts/DejaVuSans.ttf";
    private static final String BOLD = "fonts/DejaVuSans-Bold.ttf";

    private PdfFonts() {
    }

    public static Font regular(float size) throws DocumentException, IOException {
        return new Font(load(REGULAR), size);
    }

    public static Font bold(float size) throws DocumentException, IOException {
        return new Font(load(BOLD), size);
    }

    private static BaseFont load(String resource) throws DocumentException, IOException {
        try (InputStream font = PdfFonts.class.getClassLoader().getResourceAsStream(resource)) {
            if (font == null) {
                throw new IllegalStateException("Липсва шрифтът " + resource);
            }
            return BaseFont.createFont(resource, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true,
                    font.readAllBytes(), null);
        }
    }
}
