package bg.elsys.clinic.web.page;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** Sends PDFs and attached files to the browser. File names may be in Bulgarian, so they are encoded. */
final class Downloads {

    private Downloads() {
    }

    static ResponseEntity<byte[]> pdf(byte[] content, String number) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, inline(number + ".pdf"))
                .body(content);
    }

    static ResponseEntity<Resource> file(Path path, String fileName, String contentType) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, inline(fileName))
                .body(new FileSystemResource(path));
    }

    private static String inline(String fileName) {
        return ContentDisposition.inline().filename(fileName, StandardCharsets.UTF_8).build().toString();
    }
}
