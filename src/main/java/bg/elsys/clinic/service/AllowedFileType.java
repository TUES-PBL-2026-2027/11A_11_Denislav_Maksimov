package bg.elsys.clinic.service;

import java.util.Arrays;
import java.util.Optional;

/**
 * The kinds of files that may be attached to a visit. A file is recognised by its first bytes and not by its
 * name, because anyone can rename a program to scan.pdf.
 */
enum AllowedFileType {
    PDF("application/pdf", 0x25, 0x50, 0x44, 0x46),
    PNG("image/png", 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
    JPEG("image/jpeg", 0xFF, 0xD8, 0xFF);

    private final String contentType;
    private final byte[] signature;

    AllowedFileType(String contentType, int... signature) {
        this.contentType = contentType;
        this.signature = new byte[signature.length];
        for (int index = 0; index < signature.length; index++) {
            this.signature[index] = (byte) signature[index];
        }
    }

    /** The type of a file, or empty when such files are not allowed. */
    static Optional<AllowedFileType> of(byte[] content) {
        return Arrays.stream(values()).filter(type -> type.matches(content)).findFirst();
    }

    String contentType() {
        return contentType;
    }

    private boolean matches(byte[] content) {
        return content.length >= signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }
}
