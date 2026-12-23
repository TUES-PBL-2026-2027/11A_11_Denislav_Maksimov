package bg.elsys.clinic.domain;

import java.util.Objects;

/**
 * An amount of money in euro cents (1 € = 100 cents). Amounts are whole numbers, so
 * there are no rounding errors when money is added or split between the patient and the NHIF.
 */
public record Money(long cents) {

    public static final Money ZERO = new Money(0);

    private static final int PERCENT_BASE = 100;
    private static final int HALF = PERCENT_BASE / 2;
    private static final int CENTS_PER_EURO = 100;

    public Money {
        Objects.requireNonNull(cents, "cents");
    }

    public static Money ofEuros(String euros) {
        String[] parts = euros.trim().split("[.,]");
        long whole = Long.parseLong(parts[0]);
        long fraction = 0;
        if (parts.length > 1) {
            String digits = (parts[1] + "00").substring(0, 2);
            fraction = Long.parseLong(digits);
        }
        return new Money(whole * CENTS_PER_EURO + fraction);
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
            throw new IllegalArgumentException("Процентът трябва да е между 0 и 100");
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
