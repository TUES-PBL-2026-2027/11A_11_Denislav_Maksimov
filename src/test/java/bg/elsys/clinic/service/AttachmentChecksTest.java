package bg.elsys.clinic.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class AttachmentChecksTest {

    @Test
    void typeComesFromTheFirstBytesNotTheName() {
        assertThat(AllowedFileType.of("%PDF-1.7 rest".getBytes(StandardCharsets.US_ASCII)))
                .contains(AllowedFileType.PDF);
        assertThat(AllowedFileType.of(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}))
                .contains(AllowedFileType.PNG);
        assertThat(AllowedFileType.of(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}))
                .contains(AllowedFileType.JPEG);
    }

    @Test
    void executablesAndHtmlAreRefused() {
        assertThat(AllowedFileType.of("<html>".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(AllowedFileType.of(new byte[]{'M', 'Z', 0})).isEmpty();
        assertThat(AllowedFileType.of(new byte[0])).isEmpty();
    }

    @Test
    void namesLoseTheirFoldersAndControlCharacters() {
        assertThat(AttachmentService.safeName("..\\..\\etc\\passwd")).isEqualTo("passwd");
        assertThat(AttachmentService.safeName("/tmp/scan\n1.pdf")).isEqualTo("scan1.pdf");
        assertThat(AttachmentService.safeName("   ")).isEqualTo("file");
        assertThat(AttachmentService.safeName(null)).isEqualTo("file");
    }
}
