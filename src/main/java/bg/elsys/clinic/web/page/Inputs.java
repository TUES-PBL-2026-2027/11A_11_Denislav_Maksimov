package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.function.Function;

/**
 * Turns form text into values. A wrong or missing value throws IllegalArgumentException with a message
 * in Bulgarian, and the page shows that message to the user.
 */
final class Inputs {

    private static final BigDecimal MAX_PRICE = new BigDecimal("100000");
    private static final int PRICE_DECIMALS = 2;

    private Inputs() {
    }

    static String text(String value) {
        return value == null ? "" : value.trim();
    }

    static String optionalText(String value) {
        return parse(value, Function.identity(), "");
    }

    static Long optionalId(String value) {
        return parse(value, Long::valueOf, "Невалидна стойност: ");
    }

    static Long requiredId(String value, String what) {
        return required(optionalId(value), "Изберете " + what);
    }

    static Integer optionalInt(String value) {
        return parse(value, Integer::valueOf, "Невалидно число: ");
    }

    static int requiredInt(String value, String what) {
        return required(optionalInt(value), "Въведете " + what);
    }

    /** Accepts a dot or a comma as the decimal separator. */
    static BigDecimal optionalDecimal(String value) {
        return parse(value, text -> new BigDecimal(text.replace(',', '.')), "Невалидно число: ");
    }

    static BigDecimal requiredDecimal(String value, String what) {
        return required(optionalDecimal(value), "Въведете " + what);
    }

    /** A price in euros: not negative, with at most two decimals. */
    static Money requiredPrice(String value) {
        BigDecimal price = requiredDecimal(value, "цена").stripTrailingZeros();
        if (price.signum() < 0 || price.scale() > PRICE_DECIMALS || price.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Цената трябва да е от 0 до " + MAX_PRICE
                    + " € и с най-много два знака след запетаята");
        }
        return Money.ofEuros(price.toPlainString());
    }

    static LocalDate optionalDate(String value) {
        return parse(value, LocalDate::parse, "Невалидна дата: ");
    }

    static LocalDate dateOr(String value, LocalDate fallback) {
        LocalDate date = optionalDate(value);
        return date != null ? date : fallback;
    }

    static LocalDate requiredDate(String value, String what) {
        return required(optionalDate(value), "Въведете " + what);
    }

    static LocalDateTime requiredDateTime(String value, String what) {
        return required(parse(value, LocalDateTime::parse, "Невалидна дата и час: "), "Въведете " + what);
    }

    static LocalTime requiredTime(String value, String what) {
        return required(parse(value, LocalTime::parse, "Невалиден час: "), "Въведете " + what);
    }

    /** The value of a filled field, or null when the field is empty. */
    private static <T> T parse(String value, Function<String, T> parser, String error) {
        String trimmed = text(value);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return parser.apply(trimmed);
        } catch (NumberFormatException | DateTimeParseException wrong) {
            throw new IllegalArgumentException(error + trimmed, wrong);
        }
    }

    private static <T> T required(T value, String error) {
        if (value == null) {
            throw new IllegalArgumentException(error);
        }
        return value;
    }
}
