package bg.elsys.clinic.domain;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * A Bulgarian personal number (ЕГН). It is checked when it is created, so an invalid number
 * never reaches the rest of the system.
 *
 * <p>The first six digits hold the birth date. The month digits also show the century:
 * 01–12 for 1900–1999, 21–32 for 1800–1899 and 41–52 for 2000–2099. The last digit is a
 * control digit computed from the first nine.
 */
public record Egn(String value) {

    static final int LENGTH = 10;
    static final int CONTROL_DIGIT_INDEX = 9;
    static final int MODULUS = 11;

    private static final int[] WEIGHTS = {2, 4, 8, 5, 10, 9, 7, 3, 6};
    private static final int VISIBLE_DIGITS = 4;
    private static final int MONTHS_IN_YEAR = 12;
    private static final int MONTH_OFFSET_STEP = 20;
    /** The first year of a century, by the number that is added to the month. */
    private static final Map<Integer, Integer> CENTURY_BY_MONTH_OFFSET = Map.of(0, 1900, 20, 1800, 40, 2000);
    private static final Pattern DIGITS_ONLY = Pattern.compile("\\d{" + LENGTH + "}");

    public Egn {
        if (value == null || !DIGITS_ONLY.matcher(value).matches()) {
            throw new IllegalArgumentException("ЕГН трябва да е точно " + LENGTH + " цифри");
        }
        birthDate(value);
        if (controlDigit(value) != digitAt(value, CONTROL_DIGIT_INDEX)) {
            throw new IllegalArgumentException("Грешна контролна цифра в ЕГН");
        }
    }

    /** Returns the number if it is valid, or throws {@link IllegalArgumentException}. */
    public static Egn parse(String raw) {
        return new Egn(raw == null ? null : raw.trim());
    }

    public static boolean isValid(String raw) {
        try {
            parse(raw);
            return true;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    public LocalDate birthDate() {
        return birthDate(value);
    }

    /** Shows only the last four digits, for example {@code ******1234}. */
    public String masked() {
        return "*".repeat(LENGTH - VISIBLE_DIGITS) + value.substring(LENGTH - VISIBLE_DIGITS);
    }

    /** Computes the control digit for the first nine digits of a number. */
    public static int controlDigit(String tenDigits) {
        int sum = 0;
        for (int i = 0; i < CONTROL_DIGIT_INDEX; i++) {
            sum += digitAt(tenDigits, i) * WEIGHTS[i];
        }
        int remainder = sum % MODULUS;
        return remainder == MODULUS - 1 ? 0 : remainder;
    }

    private static LocalDate birthDate(String digits) {
        int year = Integer.parseInt(digits.substring(0, 2));
        int monthCode = Integer.parseInt(digits.substring(2, 4));
        int day = Integer.parseInt(digits.substring(4, 6));
        int offset = monthCode / MONTH_OFFSET_STEP * MONTH_OFFSET_STEP;
        int month = monthCode - offset;
        Integer century = CENTURY_BY_MONTH_OFFSET.get(offset);
        if (century == null || month < 1 || month > MONTHS_IN_YEAR) {
            throw new IllegalArgumentException("Невалиден месец в ЕГН");
        }
        try {
            return LocalDate.of(century + year, month, day);
        } catch (DateTimeException invalidDate) {
            throw new IllegalArgumentException("Невалидна дата в ЕГН", invalidDate);
        }
    }

    private static int digitAt(String digits, int index) {
        return digits.charAt(index) - '0';
    }

    @Override
    public String toString() {
        return masked();
    }
}
