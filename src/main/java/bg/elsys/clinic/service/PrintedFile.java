package bg.elsys.clinic.service;

/**
 * A finished PDF, ready to be sent to the user.
 *
 * @param number the number of the document, used as the file's name
 */
public record PrintedFile(String number, byte[] content) {
}
