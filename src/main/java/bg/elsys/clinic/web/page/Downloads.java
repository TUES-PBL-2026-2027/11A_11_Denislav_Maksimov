package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.AttachmentService;
import bg.elsys.clinic.service.PrintedFile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** Sends PDFs and attached files to the browser. File names may be in Bulgarian, so they are encoded. */
final class Downloads {

    private Downloads() {
    }

    static ResponseEntity<byte[]> pdf(PrintedFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, inline(file.number() + ".pdf"))
                .body(file.content());
    }

    static ResponseEntity<Resource> file(AttachmentService.StoredFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, inline(file.fileName()))
                .body(new FileSystemResource(file.path()));
    }

    private static String inline(String fileName) {
        return ContentDisposition.inline().filename(fileName, StandardCharsets.UTF_8).build().toString();
    }
}
