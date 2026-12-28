package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InputsTest {

    @Test
    void emptyOptionalFieldMeansNoValue() {
        assertThat(Inputs.optionalText("   ")).isNull();
        assertThat(Inputs.optionalInt("")).isNull();
        assertThat(Inputs.optionalDate(null)).isNull();
        assertThat(Inputs.dateOr("", LocalDate.of(2026, 12, 3))).isEqualTo(LocalDate.of(2026, 12, 3));
    }

    @Test
    void decimalsMayHaveACommaOrADot() {
        assertThat(Inputs.optionalDecimal(" 36,6 ")).isEqualTo(new BigDecimal("36.6"));
        assertThat(Inputs.optionalDecimal("36.6")).isEqualTo(new BigDecimal("36.6"));
    }

    @Test
    void wrongValueIsNamedInTheMessage() {
        assertThatThrownBy(() -> Inputs.optionalInt("осем")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Невалидно число: осем");
        assertThatThrownBy(() -> Inputs.optionalDate("31.12.2026")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Невалидна дата: 31.12.2026");
        assertThatThrownBy(() -> Inputs.requiredTime("25:00", "начало")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void missingRequiredFieldIsNamedInTheMessage() {
        assertThatThrownBy(() -> Inputs.requiredId("", "лекар")).hasMessage("Изберете лекар");
        assertThatThrownBy(() -> Inputs.requiredInt(null, "дни")).hasMessage("Въведете дни");
    }

    @Test
    void priceHasLimitsAndAtMostTwoDecimals() {
        assertThat(Inputs.requiredPrice("0")).isEqualTo(Money.ZERO);
        assertThat(Inputs.requiredPrice("100000")).isEqualTo(Money.ofEuros("100000"));
        assertThat(Inputs.requiredPrice("40,50")).isEqualTo(Money.ofEuros("40,50"));
        for (String wrong : new String[]{"-1", "100000,01", "1,234"}) {
            assertThatThrownBy(() -> Inputs.requiredPrice(wrong)).as(wrong).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
