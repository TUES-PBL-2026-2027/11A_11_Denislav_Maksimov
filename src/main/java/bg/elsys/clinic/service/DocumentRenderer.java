package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.MedicalDocument;

import java.net.URI;

/**
 * Turns a document into a file that can be printed. The document decides what text it has;
 * the renderer decides how it looks.
 */
public interface DocumentRenderer {

    /** @param verificationUrl the address that the QR code on the document points to */
    byte[] render(MedicalDocument document, URI verificationUrl);

    byte[] render(PrintedForm form);
}
