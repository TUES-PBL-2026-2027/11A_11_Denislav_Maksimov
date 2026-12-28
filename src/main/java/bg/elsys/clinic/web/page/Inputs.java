package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.service.MedicalRecordService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Turns form text into values. A wrong or missing value throws IllegalArgumentException with a message
 * in Bulgarian, and the page shows that message to the user.
 */
final class Inputs {

    private static final BigDecimal MAX_PRICE = new BigDecimal("100000");

    private Inputs() {
    }

    static String text(String value) {
        return value == null ? "" : value.trim();
    }

    static String optionalText(String value) {
        String trimmed = text(value);
        return trimmed.isEmpty() ? null : trimmed;
    }

    static Long requiredId(String value, String what) {
        Long id = optionalId(value);
        if (id == null) {
            throw new IllegalArgumentException("Изберете " + what);
        }
        return id;
    }

    static Long optionalId(String value) {
        String trimmed = text(value);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(trimmed);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Невалидна стойност: " + trimmed);
        }
    }

    static Integer optionalInt(String value) {
        String trimmed = text(value);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(trimmed);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Невалидно число: " + trimmed);
        }
    }

    static int requiredInt(String value, String what) {
        Integer number = optionalInt(value);
        if (number == null) {
            throw new IllegalArgumentException("Въведете " + what);
        }
        return number;
    }

    /** Accepts a dot or a comma as the decimal separator. */
    static BigDecimal optionalDecimal(String value) {
        String trimmed = text(value).replace(',', '.');
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(trimmed);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Невалидно число: " + value);
        }
    }

    static BigDecimal requiredDecimal(String value, String what) {
        BigDecimal number = optionalDecimal(value);
        if (number == null) {
            throw new IllegalArgumentException("Въведете " + what);
        }
        return number;
    }

    /** A price in euros: not negative, with at most two decimals. */
    static Money requiredPrice(String value) {
        BigDecimal price = requiredDecimal(value, "цена").stripTrailingZeros();
        if (price.signum() < 0 || price.scale() > 2 || price.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Цената трябва да е от 0 до " + MAX_PRICE
                    + " € и с най-много два знака след запетаята");
        }
        return Money.ofEuros(price.toPlainString());
    }

    static MedicalRecordService.MeasurementValues measurement(String weightKg, String heightCm, String temperatureC,
                                                              String pulse, String systolic, String diastolic) {
        return new MedicalRecordService.MeasurementValues(optionalDecimal(weightKg), optionalInt(heightCm),
                optionalDecimal(temperatureC), optionalInt(pulse), optionalInt(systolic), optionalInt(diastolic));
    }

    static LocalDate optionalDate(String value) {
        String trimmed = text(value);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(trimmed);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Невалидна дата: " + trimmed);
        }
    }

    static LocalDate requiredDate(String value, String what) {
        LocalDate date = optionalDate(value);
        if (date == null) {
            throw new IllegalArgumentException("Въведете " + what);
        }
        return date;
    }

    static LocalDateTime requiredDateTime(String value, String what) {
        String trimmed = text(value);
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Въведете " + what);
        }
        try {
            return LocalDateTime.parse(trimmed);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Невалидна дата и час: " + trimmed);
        }
    }

    static LocalTime requiredTime(String value, String what) {
        String trimmed = text(value);
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Въведете " + what);
        }
        try {
            return LocalTime.parse(trimmed);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Невалиден час: " + trimmed);
        }
    }
}
