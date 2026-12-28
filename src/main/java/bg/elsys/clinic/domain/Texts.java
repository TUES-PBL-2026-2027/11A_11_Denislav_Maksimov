package bg.elsys.clinic.domain;

/**
 * Checks for text that a person typed. Every entity uses the same ones, so an empty name is refused
 * the same way everywhere.
 */
final class Texts {

    private Texts() {
    }

    /** The trimmed text, or an {@link IllegalArgumentException} with the message when it is empty. */
    static String required(String value, String message) {
        String text = optional(value);
        if (text == null) {
            throw new IllegalArgumentException(message);
        }
        return text;
    }

    /** The trimmed text, or {@code null} when it is empty. */
    static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** @param field what the text is, with the article, for example "Адресът" */
    static void requireLength(String value, int max, String field) {
        if (value != null && value.trim().length() > max) {
            throw new IllegalArgumentException(field + " може да е най-много " + max + " знака");
        }
    }
}
