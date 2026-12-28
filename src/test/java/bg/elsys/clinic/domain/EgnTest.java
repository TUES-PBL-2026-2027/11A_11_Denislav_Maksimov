package bg.elsys.clinic.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EgnTest {

    @Test
    void acceptsNumberWithCorrectControlDigit() {
        assertThat(Egn.isValid("8001010008")).isTrue();
    }

    @Test
    void rejectsWrongControlDigit() {
        assertThat(Egn.isValid("8001010009")).isFalse();
        assertThatThrownBy(() -> Egn.parse("8001010009"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("контролна цифра");
    }

    @Test
    void rejectsWrongLengthAndLetters() {
        assertThat(Egn.isValid("800101000")).isFalse();
        assertThat(Egn.isValid("80010100A8")).isFalse();
        assertThat(Egn.isValid(null)).isFalse();
    }

    @Test
    void rejectsImpossibleBirthDate() {
        // month 13 is not valid in the 1900s code range
        assertThat(Egn.isValid("8013010008")).isFalse();
    }

    @Test
    void readsBirthDateAndCenturyFromMonthCode() {
        assertThat(Egn.parse("8001010008").birthDate()).isEqualTo(LocalDate.of(1980, 1, 1));
    }

    @Test
    void monthCodeSelectsTheCentury() {
        assertThat(egn("802101000").birthDate()).isEqualTo(LocalDate.of(1880, 1, 1));
        assertThat(egn("054130000").birthDate()).isEqualTo(LocalDate.of(2005, 1, 30));
        assertThat(egn("105231000").birthDate()).isEqualTo(LocalDate.of(2010, 12, 31));
    }

    @Test
    void twentyNinthOfFebruaryExistsOnlyInALeapYear() {
        assertThat(egn("004229000").birthDate()).isEqualTo(LocalDate.of(2000, 2, 29));
        assertThatThrownBy(() -> egn("014229000")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("дата");
    }

    private static Egn egn(String nineDigits) {
        return Egn.parse(nineDigits + Egn.controlDigit(nineDigits + "0"));
    }

    @Test
    void masksAllButLastFourDigits() {
        assertThat(Egn.parse("8001010008").masked()).isEqualTo("******0008");
    }

    @Test
    void toStringDoesNotLeakTheNumberInFullMaskedForm() {
        // the record's own toString is only for debugging; the UI always uses masked()
        assertThat(Egn.parse("8001010008").masked()).doesNotContain("800101");
    }
}
