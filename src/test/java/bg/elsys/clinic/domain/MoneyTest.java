package bg.elsys.clinic.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void parsesEurosWithDotOrComma() {
        assertThat(Money.ofEuros("40,00").cents()).isEqualTo(4000);
        assertThat(Money.ofEuros("40.5").cents()).isEqualTo(4050);
        assertThat(Money.ofEuros("7").cents()).isEqualTo(700);
    }

    @Test
    void printsInBulgarianFormat() {
        assertThat(Money.ofEuros("40,00").toString()).isEqualTo("40,00 €");
        assertThat(Money.ofEuros("0,05").toString()).isEqualTo("0,05 €");
    }

    @Test
    void percentRoundsHalfUp() {
        // 60% of 40,00 € is 24,00 €
        assertThat(Money.ofEuros("40,00").percent(60).cents()).isEqualTo(2400);
        // 50% of 0,05 € is 0,025 €, which rounds up to 0,03 €
        assertThat(new Money(5).percent(50).cents()).isEqualTo(3);
        // 50% of 0,03 € is 0,015 €, which rounds up to 0,02 €
        assertThat(new Money(3).percent(50).cents()).isEqualTo(2);
    }

    @Test
    void addsAndSubtracts() {
        assertThat(Money.ofEuros("40,00").minus(Money.ofEuros("24,00"))).isEqualTo(Money.ofEuros("16,00"));
        assertThat(Money.ZERO.minus(Money.ofEuros("10,00")).isNegative()).isTrue();
    }

    @Test
    void rejectsMalformedAmounts() {
        for (String wrong : new String[]{"abc", "", "-5", "1.2.3", "40,567"}) {
            assertThatThrownBy(() -> Money.ofEuros(wrong)).as(wrong).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
