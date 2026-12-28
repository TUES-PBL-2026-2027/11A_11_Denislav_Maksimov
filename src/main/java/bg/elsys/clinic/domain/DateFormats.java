package bg.elsys.clinic.domain;

import java.time.format.DateTimeFormatter;

/**
 * How dates and times are written for people, on documents, reports and in messages.
 */
public final class DateFormats {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private DateFormats() {
    }
}
