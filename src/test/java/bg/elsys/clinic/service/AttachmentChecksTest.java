package bg.elsys.clinic.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class AttachmentChecksTest {

    @Test
    void typeComesFromTheFirstBytesNotTheName() {
        assertThat(AttachmentService.sniff("%PDF-1.7 rest".getBytes(StandardCharsets.US_ASCII)))
                .isEqualTo("application/pdf");
        assertThat(AttachmentService.sniff(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}))
                .isEqualTo("image/png");
        assertThat(AttachmentService.sniff(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}))
                .isEqualTo("image/jpeg");
    }

    @Test
    void executablesAndHtmlAreRefused() {
        assertThat(AttachmentService.sniff("<html>".getBytes(StandardCharsets.US_ASCII))).isNull();
        assertThat(AttachmentService.sniff(new byte[]{'M', 'Z', 0})).isNull();
        assertThat(AttachmentService.sniff(new byte[0])).isNull();
    }

    @Test
    void namesLoseTheirFoldersAndControlCharacters() {
        assertThat(AttachmentService.safeName("..\\..\\etc\\passwd")).isEqualTo("passwd");
        assertThat(AttachmentService.safeName("/tmp/scan\n1.pdf")).isEqualTo("scan1.pdf");
        assertThat(AttachmentService.safeName("   ")).isEqualTo("file");
        assertThat(AttachmentService.safeName(null)).isEqualTo("file");
    }
}
