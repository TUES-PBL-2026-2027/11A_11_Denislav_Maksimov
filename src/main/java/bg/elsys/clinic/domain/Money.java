package bg.elsys.clinic.domain;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * An amount of money in euro cents (1 € = 100 cents). Amounts are whole numbers, so
 * there are no rounding errors when money is added or split between the patient and the NHIF.
 */
public record Money(long cents) {

    public static final Money ZERO = new Money(0);

    private static final int PERCENT_BASE = 100;
    private static final int HALF = PERCENT_BASE / 2;
    private static final int CENTS_PER_EURO = 100;
    private static final int CENT_DIGITS = 2;
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,12}(\\.\\d{1," + CENT_DIGITS + "})?");

    /** Reads an amount such as "40", "40,5" or "40.50". Anything else is refused. */
    public static Money ofEuros(String euros) {
        String text = euros.trim().replace(',', '.');
        if (!AMOUNT.matcher(text).matches()) {
            throw new IllegalArgumentException("Невалидна сума: " + euros);
        }
        return new Money(new BigDecimal(text).movePointRight(CENT_DIGITS).longValueExact());
    }

    public Money plus(Money other) {
        return new Money(cents + other.cents);
    }

    public Money minus(Money other) {
        return new Money(cents - other.cents);
    }

    /** The given percentage of this amount, rounded half up to the nearest cent. */
    public Money percent(int percent) {
        if (percent < 0 || percent > PERCENT_BASE) {
            throw new IllegalArgumentException("Процентът трябва да е между 0 и " + PERCENT_BASE);
        }
        return new Money((cents * percent + HALF) / PERCENT_BASE);
    }

    public boolean isNegative() {
        return cents < 0;
    }

    /** For example {@code 40,00 €} */
    @Override
    public String toString() {
        long absolute = Math.abs(cents);
        String sign = cents < 0 ? "-" : "";
        return String.format("%s%d,%02d €", sign, absolute / CENTS_PER_EURO, absolute % CENTS_PER_EURO);
    }
}
